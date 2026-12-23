# 智药速达 AI Agent

这是[智药速达微服务平台](../README.md)的 AI Agent 服务，已经接入 Java 药品工具、真实模型、结构化输出和 SSE 阶段进度。

配置示例默认使用 `mock` 模式，无需模型密钥。实际模式由进程环境或 `.env` 中的 `AI_MODE` 决定。

[2.2 前置路由与工具权限](docs/前置路由与工具权限.md)默认关闭。运行 `python -B -m tests.route_replay` 可用固定假模型对照 37 条消息，不需要改动真实配置。

[2.3 多轮上下文与验收](docs/多轮上下文与验收.md)说明商品指代、换人隔离、风险预检和新旧请求兼容。状态由 Java 按会话管理，默认关闭。

[2.4 多意图、取消与并发](docs/多意图与取消.md)说明主次任务、跨任务隔离、停止信号和本机回放。恢复入口默认关闭。

[第四阶段检索对照与流程回退](docs/第四阶段检索对照.md)记录结构化查询、关键词与字符向量对照，以及规格、订单和转接流程的版本管理。资料引用由 Java 复核，默认关闭。

## 1. 你会学到什么

- FastAPI 如何接收和校验 JSON 请求。
- Pydantic 如何定义稳定的数据契约。
- 原生 SDK 如何发送工具声明、接收函数调用、回填结果并生成结构化草稿。
- Python Agent 为什么通过 Java 工具查询药品，而不是直接访问 MySQL。
- 如何用配置切换模拟模式和真实模型。

## 2. 目录说明

```text
medicine-agent/
├─ app/main.py                 # 程序入口：创建 FastAPI
├─ app/api/                    # HTTP 路由、依赖和内部令牌校验
├─ app/core/                   # 环境配置、系统提示词
├─ app/models/                 # 请求、响应和结构化输出
├─ app/core/llm_client.py      # OpenAI 兼容 Chat Completions 异步客户端
├─ app/agent/factory.py        # 组装模型、系统提示和工具
├─ app/agent/orchestrator.py   # 控制模型调用、工具回填、预算和终态校验
├─ app/agent/policy.py         # 沿用第一阶段风险预检和本轮证据检查
├─ app/tools/registry.py       # 校验工具名与参数，执行有并发上限的只读查询
├─ app/tools/drug_tools.py     # Agent 可调用的 Java 药品只读工具
├─ app/services/agent_service.py # mock/真实模型的统一编排入口
├─ tests/                      # 不调用真实模型的回归测试
├─ environment.yml             # Conda 环境定义，环境名 medicine
├─ .env.example               # 配置示例
└─ requirements.txt           # Python 依赖
```

阅读顺序建议：

1. `app/main.py`
2. `app/api/routes.py`
3. `app/models/chat.py`
4. `app/services/agent_service.py`
5. `app/agent/factory.py`
6. `app/agent/orchestrator.py`
7. `app/tools/registry.py`、`app/tools/drug_tools.py`

## 3. 1.5 阶段的执行方式

服务通过 OpenAI Python SDK 的 `AsyncOpenAI` 调用 DeepSeek 兼容地址。沿用原有 Java 请求和响应结构，前端无需修改。编排器在每个请求内创建消息列表和调用记录，上层服务显式传入本轮的 Evidence。不同用户不会共享查询结果。

- 模型可请求三个 Java 只读工具。先搜索，再使用该轮返回的商品 ID 查询详情和规格。整批参数通过检查后才执行，最多同时发起 3 次读取。
- `AgentReply` 是最后一步使用的结构化提交函数，不是第四个 Java 接口。它必须单独提交。若模型返回文本，允许提取单个 JSON 对象，再按相同的 Pydantic 规则校验。
- 最后一轮只允许生成最终草稿。工具不可用、已用满工具预算时也只接收最终结果。超时、工具越权、输出截断和结构异常均不能出卡。同步失败返回受控错误，流式失败以 error 事件结束。
- SDK 不隐式重发请求。Java 对已完成回执的重放与显式重试沿用第一阶段策略。每次 HTTP 的 requestId 不作为模型提示词内容。

| 环境变量 | 默认值 | 作用 |
| --- | ---: | --- |
| `MODEL_TIMEOUT_SECONDS` | 60 | 单次 SDK 网络超时设置 |
| `AI_ROUND_TIMEOUT_SECONDS` | 240 | 整轮模型与工具执行期限，不计 Java 最终复核 |
| `AI_MAX_MODEL_CALLS` | 6 | 包括最终草稿在内的模型请求上限 |
| `AI_MAX_TOOL_CALLS` | 12 | 整轮查询工具调用数上限 |
| `AI_REQUEST_TIMEOUT_SECONDS` | 30 | 现有 Java 工具 HTTP 超时设置 |

## 4. Conda 环境与依赖

推荐 Python 3.11。`requirements.txt` 直接声明 `openai` 与 `python-dotenv`。更新已有环境无需卸载其他项目使用的包。首次创建环境时执行以下命令。


```powershell
cd medicine-agent
conda env create -f environment.yml
conda activate medicine
Copy-Item .env.example .env
```

如果 `medicine` 环境已经存在，只需安装或更新依赖：

```powershell
Set-Location ./medicine-agent
conda activate medicine
python -m pip install -r requirements.txt
```

也可以不激活环境，直接执行 `conda run -n medicine python -m pip install -r requirements.txt`。

## 5. 启动

```powershell
.\scripts\start.ps1
```

启动脚本内部使用 `conda run -n medicine`，不会误用系统 Python。手动启动则使用：

```powershell
conda activate medicine
python -m uvicorn app.main:app --host 127.0.0.1 --port 8090 --reload
```

仅在本机开发、不使用 Docker 时，可以后台运行：

```powershell
.\scripts\start-background.ps1 -Mock
```

该脚本会从 `..\medicine-cloud\.env` 注入与 Java 一致的内部令牌，并把
Java 工具地址固定为网关 `http://127.0.0.1:9000`。`-Mock` 会覆盖本地真实模型配置，适合
联调且不会产生模型费用。停止后台进程使用 `scripts\stop-background.ps1`。

已部署第一阶段微服务时，可单独重建并重启 Agent 容器。首次部署请先按平台脚本构建 Java 制品和启动依赖。

```powershell
cd ..\medicine-cloud
docker compose --env-file .env -f deploy/docker-compose.yml --profile apps up -d --build --no-deps medicine-agent
```

容器内的固定调用路径为：

- Java AI 服务 → `http://medicine-agent:8090/internal/agent/runs`
- Java AI 流式服务 → `http://medicine-agent:8090/internal/agent/runs/stream`
- Agent → `http://medicine-cloud-gateway:9000`

Compose 从本项目 `.env` 读取模型配置，但会用微服务 `.env` 中的
`MEDICINE_AI_SERVICE_TOKEN` 覆盖内部令牌。Agent 端口只映射到
`127.0.0.1:8090`，不会直接暴露到公网。

启动后可以访问：

- 健康检查：`http://127.0.0.1:8090/internal/health`
- SSE 流式执行：`POST http://127.0.0.1:8090/internal/agent/runs/stream`
- Swagger：`http://127.0.0.1:8090/docs`

## 6. 测试 mock 模式

健康检查：

```powershell
Invoke-RestMethod http://127.0.0.1:8090/internal/health
```

执行一次 Agent：

```powershell
$headers = @{ "X-Internal-Token" = "dev-only-change-me" }
$body = @{
  requestId = "learn-001"
  conversationId = 1
  message = "鼻塞一天了"
  recentMessages = @()
} | ConvertTo-Json

Invoke-RestMethod `
  -Method Post `
  -Uri http://127.0.0.1:8090/internal/agent/runs `
  -Headers $headers `
  -ContentType "application/json" `
  -Body $body
```

mock 模式只证明接口、配置和数据结构可以工作，不代表已经实现药品推荐。

## 7. 运行测试

```powershell
conda run -n medicine python -m pytest
```

测试使用模拟模式、注入的假模型或真实 SDK 配合内存 HTTP 传输桩，不访问外部服务。`tests/test_native_orchestrator.py` 覆盖循环和预算，`tests/test_sdk_contract.py` 验证真实 SDK 的请求体、工具回填、服务生命周期和错误事件。`tests/drug_information_test.py` 只在手动执行时运行，真实模式可能产生费用。

## 8. 切换真实模型

编辑本地 `.env`：

```text
AI_MODE=deepseek
MODEL_PROVIDER=openai
MODEL_BASE_URL=https://api.deepseek.com
MODEL_API_KEY=你的密钥
MODEL=你有权限使用的模型名
```

然后重启服务。不要提交 `.env`，根目录 `.gitignore` 已忽略它。

当前微服务目录服务已经实现 `/api/internal/ai/tools/drugs/search`、药品详情和 SKU 查询；
Agent 通过 `9000` 网关及内部令牌读取真实目录数据，不直接访问 MySQL。

## 9. 一次请求如何运行

```text
Java 后端
  → POST /internal/agent/runs/stream
  → FastAPI 校验 JSON 和内部令牌
  → AgentService 先检查当前输入和近期用户消息中的显式拦截词
  → 命中时返回受控提示，否则进入 mock 或 deepseek 模式
  → AgentOrchestrator 读取消息与协议提示，调用 OpenAI 兼容接口
  → 模型按需调用 search_otc_drugs，再按 SPU 查询详情与规格
  → 工具向 Java 查询真实药品
  → 工具在本轮记录搜索、详情、可售规格的查询证据
  → 按 tool_call_id 回填工具结果，Pydantic 校验最终 AgentReply
  → Python 执行冲突检查，填写服务端 decision
  → Java 验证协议并复核目录和库存，提交整轮事务后公开结果
```

SSE 仅发送阶段和最终对象，禁止向浏览器透传模型草稿。同步与流式调用共用单轮策略。具体字段见 [前端与 Java 接口](docs/前端-Java-AI接口文档.md)。

## 10. 下一步学习与开发顺序

1. 由专业人员审核风险策略、追问条件和提示文案。当前策略仅作保守拦截，不评估个体用药适用性。
2. 增加客户端主动取消，并将断开信号继续传递到模型调用。
3. 完善风险规则、限流和流式链路监控。

完整设计见 [`docs/AI-Agent实现方案.md`](docs/AI-Agent实现方案.md)，文档入口见 [`docs/README.md`](docs/README.md)。

## 11. 重要提醒

- 这只是学习版骨架，不具备正式医疗安全能力。
- 风险规则和固定文案上线前必须由专业人员审核。
- 不要在代码、Git 或截图中泄露模型密钥。
- 不要让 Agent 直接写购物车、订单或库存。
