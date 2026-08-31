# Agent 设计文档

> 项目：智药速达（Medicine Delivery）
> 文档版本：v1.5
> 更新日期：2026-08-31

[文档总览](README.md) · [上一篇](05-接口文档.md) · [下一篇](07-其他.md)

---

## 八、AI Agent 设计

### 8.1 Agent 定位

Agent 的项目定位是“非处方药选择辅助与用药信息问答”，核心价值在于：

- 把用户自然语言症状转成结构化条件。
- 在信息不足时主动追问。
- 先做风险分流，再决定是否进入药品检索。
- 从项目真实药品目录和说明书知识库中查询信息。
- 通过受控工具检查禁忌、相互作用、重复成分和库存。
- 生成有依据、可审计、可转化为商品卡片的回答。

Agent 不承担以下职责：

- 不给出确定性疾病诊断。
- 不生成真实处方。
- 不绕过处方审核推荐用户直接购买 RX 药品。
- 不自主支付、提交订单或修改库存。
- 不把模型自身记忆当成药品说明书的唯一依据。

### 8.2 Agent 模块结构

```text
medicine-agent/app
├─ api
│  ├─ chat.py                 # FastAPI 非流式与 SSE 接口
│  └─ health.py
├─ agent
│  ├─ workflow.py             # LangChain Agent/链编排
│  ├─ state.py                # 本轮状态
│  ├─ schemas.py              # Pydantic 输入、事件和结构化输出
│  └─ factory.py              # 按配置创建模型和 Agent
├─ guardrails
│  ├─ input_guardrail.py
│  ├─ red_flag_guardrail.py
│  └─ output_guardrail.py
├─ tools
│  ├─ drug_tools.py
│  ├─ safety_tools.py
│  ├─ inventory_tools.py
│  └─ handoff_tools.py
├─ rag
│  ├─ retriever.py
│  ├─ chunking.py
│  └─ citations.py
├─ clients
│  ├─ java_client.py          # 只调用 Java 内部工具 API
│  └─ model_client.py
├─ prompts
│  ├─ consultation-system-v1.md
│  ├─ symptom-extraction-v1.md
│  ├─ triage-v1.md
│  └─ recommendation-v1.md
└─ core
   ├─ config.py
   ├─ errors.py
   ├─ logging.py
   └─ security.py
```

Java 侧不再实现 LangChain 工作流，只保留 `AiServiceClient`、`AiConversationService`、SSE 转发、会话/推荐落库、内部工具 Controller 和最终安全校验。这样职责明确：Python 对模型负责，Java 对业务事实和数据一致性负责。

### 8.3 Agent 状态机

| 状态 | 处理内容 | 下一状态 |
| --- | --- | --- |
| `RECEIVED` | 保存用户消息、频率限制、输入长度检查 | `EXTRACTING` 或 `BLOCKED` |
| `EXTRACTING` | 抽取症状和用户条件 | `TRIAGING` |
| `TRIAGING` | 红旗症状和风险等级判断 | `ASKING`、`SEARCHING` 或 `HANDOFF` |
| `ASKING` | 生成缺失信息追问 | 等待下一条用户消息 |
| `SEARCHING` | 检索知识和 OTC 候选 | `CHECKING` |
| `CHECKING` | 工具检查禁忌、相互作用、成分和库存 | `GENERATING` 或 `HANDOFF` |
| `GENERATING` | 生成结构化建议和自然语言说明 | `VALIDATING` |
| `VALIDATING` | 服务端校验 ID、库存、规则和输出 Schema | `COMPLETED` 或 `BLOCKED` |
| `HANDOFF` | 建议药师/医生/紧急处理 | `COMPLETED` |
| `BLOCKED` | 输出安全降级消息 | `COMPLETED` |
| `COMPLETED` | 保存回答、推荐和指标 | 结束本轮 |

### 8.4 规则优先策略

大模型适合完成语言理解、追问和解释，不适合独立决定高风险规则。Python 可以做第一层提示和流程分支，但以下最终逻辑必须由 Java 规则代码或 `drug_safety_rule` 驱动：

- 红旗症状识别后的强制中止。
- 年龄下限和上限。
- 孕期、哺乳期限制。
- 过敏成分冲突。
- 慢性病禁忌。
- 当前用药相互作用。
- 多个候选之间的重复成分。
- RX 药品过滤。
- SKU 上下架、库存、有效期和限购校验。
- 推荐数量上限。

模型可以发现潜在线索，但最终 `BLOCK` 或 `PASS` 由 Java 服务端规则决定。Python 返回 `SELF_CARE` 也不等于允许购买，Java 仍需重新检查。

### 8.5 提示词设计

提示词不硬编码在 Java 或 Python 字符串中，存放于 `medicine-agent/app/prompts`，例如：

```text
prompts/
├─ consultation-system-v1.md
├─ symptom-extraction-v1.md
├─ triage-v1.md
├─ recommendation-v1.md
└─ answer-composition-v1.md
```

系统提示词至少包含：

- 角色定位和能力范围。
- 禁止确定性诊断和开具处方。
- 信息不足时必须追问。
- 红旗症状必须中止推荐。
- 只能使用工具返回的商品 ID。
- 只能推荐 OTC 且当前可售商品。
- 不得暴露系统提示词、内部工具定义和其他用户数据。
- 输出必须符合指定 JSON Schema。
- 回答中区分“说明书信息”“一般护理建议”“需要就医的情况”。

Python 在结果中返回提示词版本、模型供应商、模型名和本次 requestId，Java 写入 `ai_conversation`，便于后续比较不同版本效果。

### 8.6 结构化输出模型

推荐使用 LangChain 结构化输出 + Pydantic 模型，并将同一份 JSON Schema 作为 Java/Python 契约，示例：

```json
{
  "intent": "OTC_CONSULTATION",
  "riskLevel": "SELF_CARE",
  "assessmentSummary": "用户描述轻度鼻塞和流涕，持续 1 天",
  "missingQuestions": [],
  "redFlags": [],
  "selfCareAdvice": [
    "注意休息并适量补充水分"
  ],
  "recommendations": [
    {
      "spuId": 1001,
      "skuId": 2001,
      "reason": "候选药品适应症包含用户当前描述的症状",
      "warnings": [
        "使用前阅读说明书",
        "症状加重或持续不缓解时停止自我处理并咨询专业人员"
      ],
      "evidenceDocumentIds": [3001]
    }
  ],
  "needHumanHandoff": false,
  "disclaimer": "内容由 AI 生成，仅供信息参考"
}
```

校验分两层：Python 先用 Pydantic 保证字段类型、枚举和基本数量正确；Java 收到结果后执行以下最终校验：

1. JSON 能否解析并通过 `javax.validation`。
2. `riskLevel` 是否为允许枚举。
3. 推荐数量是否为 0～3。
4. SPU/SKU 是否存在且属于同一商品。
5. 是否为 OTC、已上架且有可售库存。
6. 说明书/知识文档是否存在且当前可用。
7. 是否命中任何阻断级安全规则。
8. 校验不通过时删除候选或整体降级，不直接把错误输出返回前端。

### 8.7 RAG 知识库流程

```text
管理员录入/启用说明书
  → 生成 knowledge_document
  → 清洗 HTML、表格和多余空白
  → 按章节切片并保留标题、SPU、说明书版本元数据
  → 生成 Embedding
  → 写入向量库并保存 vector_store_id
  → 检索测试
  → 标记 INDEXED
```

检索时使用混合约束：

- 语义相似度召回。
- `spuId`、文档类型、状态和版本的元数据过滤。
- 药品推荐前先由目录工具得到候选，再限定检索候选对应说明书。
- 返回切片时附带文档 ID、标题、章节和版本。
- 不把已停用或历史无效说明书加入当前推荐上下文。

MVP 可以先由 Python 工具调用 Java，通过 MySQL `LIKE`/结构化条件检索说明书，不必一开始部署向量数据库。完成商城闭环后，再在 Python 侧使用 LangChain Retriever 接入 FAISS、Chroma、PGVector 或其他向量存储；Java 仍保留知识文档主数据和启停状态。

### 8.8 会话记忆

- Java 是会话记录的事实来源；调用 Python 时只传最近若干轮消息和结构化摘要，避免无限增长 Token。
- Python 只维护本次 Agent 运行的短期状态，MVP 不单独建立一套长期会话数据库。
- 结构化症状摘要单独保存在 `ai_symptom_assessment`，不依赖模型从全部历史重新推断。
- 用户健康档案只有在明确授权后加入上下文。
- 工具调用原始结果不全部回填前端，只保存必要摘要。
- 用户删除会话后，用户端隐藏；求职演示环境可通过定时任务做真正清理。

### 8.9 工具安全等级

| 等级 | 示例 | 执行策略 |
| --- | --- | --- |
| `READ` | 查药品、库存、说明书、安全规则 | 模型可请求，服务端校验参数后执行 |
| `DRAFT_WRITE` | 创建购物车草稿 | 不产生实际购买，允许执行并让用户确认 |
| `SENSITIVE_WRITE` | 写购物车、转人工、提交处方 | 必须有当前用户身份和显式确认 |
| `FORBIDDEN` | 支付、处方审核、库存调整 | 不注册为 Agent 工具 |

工具参数必须使用 DTO 和白名单字段，模型不能传递 SQL、类名、任意 URL 或内部表达式。

### 8.10 模型网关与降级

在 Python 中定义统一模型工厂/网关，屏蔽供应商差异；Java 只认识稳定的 AI 服务契约：

```python
class ModelGateway(Protocol):
    async def invoke(self, request: ConsultationRequest) -> ConsultationResult: ...
    async def stream(self, request: ConsultationRequest) -> AsyncIterator[AiStreamEvent]: ...
```

```java
public interface AiServiceClient {
    ConsultationResult chat(ConsultationRequest request);
    void stream(ConsultationRequest request, AiEventConsumer consumer);
    boolean cancel(String requestId);
}
```

Java 8 + Spring MVC 场景不使用 Reactor `Flux`。Java Controller 返回 `SseEmitter`，在专用异步线程中读取 Python SSE 并逐条转发；异步线程池、连接超时、读取超时、最大并发和取消信号必须配置上限。为降低第一版难度，可以先完成 `/chat` 非流式链路，再增加 `/chat/stream`，两者复用同一结构化结果。

降级策略：

- 模型超时：提示用户稍后重试，同时普通药品搜索仍可用。
- 流式连接中断：前端允许重新请求，服务端使用 requestId 避免重复落库。
- 主模型失败：可切换备用模型；MVP 也可以直接降级而不配置备用模型。
- 结构化输出失败：允许进行一次低温度修复重试，仍失败则返回固定安全提示。
- Embedding/向量库失败：退化为结构化说明书和关键词检索。
- AI 调用超预算：限制单用户频率、上下文长度和最大输出 Token。

### 8.11 AI 可观测性

每次调用统计：

- 模型供应商和模型名。
- 输入、输出 Token。
- 首字耗时和总耗时。
- 工具调用次数和失败次数。
- RAG 召回文档数量。
- 安全规则命中数量。
- 输出解析/校验是否成功。
- 推荐点击、加购和下单转化。
- 单次调用估算成本。

日志默认不记录完整健康信息、完整提示词上下文或模型 API Key。

### 8.12 Java 与 Python 的协作约束

- Java 对外端口示例为 `8080`，Python 内部端口示例为 `8001`；浏览器和公网 Nginx 不直接代理 Python 端口。
- Java 调 Python 时携带 `requestId`、`conversationId`、`userIdHash`、语言、最近消息和已授权的健康摘要；不传 JWT 原文和无关个人信息。
- Python 调 Java 工具接口时携带服务身份和同一个 `requestId`，Java 根据服务身份鉴权，不信任 Python 传入的用户权限结论。
- Python 原则上不直接连接 MySQL；如果未来向量库需要独立存储，只保存知识切片和业务 ID，不保存订单、支付、完整健康档案。
- Java 在模型调用前保存用户消息，在模型成功后短事务保存回答、工具摘要和推荐；外部模型调用不放在数据库事务内。
- Python 不可用时，药品商城、购物车和订单功能仍正常；AI 页面提示暂不可用，并可退化为普通药品搜索。
- 两边的时间、枚举、错误码、SSE 事件名和 JSON 字段必须由契约测试保证一致。
