# AI 药品外卖项目实现文档

> 项目暂定名：智药速达（Medicine Delivery）
> 文档版本：v1.4
> 文档日期：2026-08-31
> 项目性质：个人求职作品集、虚拟业务项目
> 后续代码目录：`D:\工作agent\medicine`
> 当前状态：基础项目骨架已创建；业务表、正式业务接口和真实模型调用尚未实现

---

## 目录

1. [项目概述](#一项目概述)
2. [技术栈](#二技术栈)
3. [总体架构与工程结构](#三总体架构与工程结构)
4. [需求分析](#四需求分析)
5. [核心业务流程](#五核心业务流程)
6. [数据库设计](#六数据库设计)
7. [接口设计](#七接口设计)
8. [AI Agent 设计](#八ai-agent-设计)
9. [安全、性能与非功能设计](#九安全性能与非功能设计)
10. [测试与验收方案](#十测试与验收方案)
11. [迭代实施计划](#十一迭代实施计划)
12. [后续改善计划](#十二后续改善计划)
13. [求职项目展示建议](#十三求职项目展示建议)
14. [参考资料](#十四参考资料)

---

# 一、项目概述

## 1.1 项目背景

本项目基于“苍穹外卖”项目的技术结构和业务思路进行二次设计，将原来的餐饮外卖场景改造成药品即时零售场景，并加入 AI Agent 用药咨询能力。

项目提供两套前端：

- 管理端 PC 网页：供管理员、运营人员、仓库人员管理药品、分类、库存、订单和 AI 会话。
- 用户端 PC 网页：供用户浏览药品、搜索药品、加入购物车、提交订单、查询配送进度，并通过 AI Agent 描述症状、获取非处方药候选建议。

本项目以求职作品集为目标，不追求真实药店生产系统的全部监管能力。为保证业务逻辑合理，系统仍保留药品规格、批次、有效期、库存、说明书、禁忌规则等有代表性的领域设计；处方药和药师审核作为可选扩展功能实现。

## 1.2 项目目标

### 业务目标

- 完成从药品管理、库存管理到用户下单、订单履约的完整业务闭环。
- 支持用户按照分类、名称、症状标签、品牌等方式查找药品。
- 支持批次和有效期管理，体现药品业务与普通商品业务的区别。
- 提供 AI 对话式问询，根据用户描述生成风险提示和非处方药候选建议。
- 保留处方上传、药师审核等扩展接口，使项目具有进一步演进空间。

### 技术目标

- 延续苍穹外卖的 Maven 多模块和 Controller、Service、Mapper 分层结构。
- 管理端和用户端都建设为 PC 网页，使用 Vue 3、JavaScript、Vue CLI 和 Webpack，不使用 TypeScript、Vite 或移动端组件库。
- Java 后端使用 Java 8、Spring Boot 2.7.3、MyBatis-Plus、MySQL 8 和 Redis，最大程度延续当前苍穹外卖依赖及编码方式。
- AI 能力拆为 Python 服务，使用 LangChain 完成模型接入、结构化输出、RAG 和工具调用；Java 通过内部 HTTP/SSE 与其协作。
- 展示认证鉴权、RBAC、AOP 审计、事务、缓存、幂等、库存并发控制等工程能力。
- 提供 Swagger/OpenAPI、自动化测试、Docker Compose 和完整 README，保证项目可演示、可部署。

## 1.3 项目范围

### MVP 必须实现

- 管理员登录、员工与角色管理。
- 药品分类、品牌、药品 SPU、药品 SKU 管理。
- 药品图片和说明书管理。
- 批次库存、有效期和库存流水管理。
- 用户注册登录、个人资料和收货地址管理。
- 药品浏览、搜索、详情、购物车和结算。
- 创建订单、模拟支付、取消订单、订单状态流转。
- AI 会话、症状信息收集、风险分级、OTC 药品候选推荐。
- AI 工具调用日志、推荐记录和用户反馈。
- 管理端工作台和基础统计。

### 第二阶段建议实现

- 处方图片上传。
- 处方药购买限制。
- 药师审核、驳回和审核记录。
- WebSocket 或站内通知。
- 退款和售后处理。
- 向量知识库和说明书 RAG。
- 更完整的 AI 安全评测集。

### 暂不实现或仅保留接口

- 真实微信、支付宝支付签约。
- 真实地图骑手调度和物流平台对接。
- 多商户入驻和平台结算。
- 医院电子处方平台对接。
- 真实医疗诊断、在线问诊、医生开方。
- 真实冷链硬件和温湿度设备接入。
- 微服务拆分、分布式事务和超大规模集群。

## 1.4 产品亮点

- 不是简单把“菜品”改名为“药品”，而是引入 SPU、SKU、批次、有效期、说明书和安全规则。
- AI Agent 不是普通聊天机器人，可以调用药品查询、库存查询、说明书检索、安全规则检查和购物车草稿工具。
- 推荐结果只引用数据库中真实存在且可售的 SKU，避免模型虚构商品。
- 模型输出、知识库版本、工具调用和安全规则结果均可审计。
- 管理端和用户端均采用 Vue 3，后端结构与苍穹外卖保持连续性，便于展示项目演进能力。

## 1.5 术语说明

| 术语 | 说明 |
| --- | --- |
| SPU | 标准化药品信息，例如“布洛芬缓释胶囊”这一类商品 |
| SKU | 可销售的具体规格，例如“0.3g × 20 粒/盒” |
| OTC | 非处方药，可在本项目中直接购买 |
| RX | 处方药，扩展阶段需要处方和药师审核 |
| 批次 | 同一 SKU 的具体生产批号，具有生产日期、有效期和独立库存 |
| FEFO | 先到期先出库，优先消耗有效期更近的合格批次 |
| RAG | 检索增强生成，从说明书知识库检索资料后再交给模型回答 |
| Tool Calling | 模型请求应用程序执行受控工具，由应用决定是否真正执行 |
| Agent | 能够进行多轮问询、调用工具并根据结果生成回答的 AI 应用层 |

## 1.6 尚待确认但不阻塞搭框架的决策

| 决策 | 本文档当前默认值 | 后续可选项 |
| --- | --- | --- |
| 大模型供应商 | Python 侧做可配置适配器，不写死供应商 | 云模型 API、本地 Ollama 或兼容 OpenAI 协议的服务 |
| AI MVP 是否首版流式 | 先打通非流式 `/chat`，再增加 SSE `/chat/stream` | 如果希望优先展示体验，也可阶段 5 直接做 SSE |
| 用户登录 | 开发环境账号密码 + 固定验证码均可演示 | 后续接真实短信服务 |
| 向量库 | MVP 不部署，先使用 MySQL 结构化/关键词检索 | 第二阶段再选择 FAISS、Chroma、PGVector 等 |
| 前端目标分辨率 | PC 常见宽屏，内容区约 `1200px` | 后续再补平板或移动端，本阶段不做 |

---

# 二、技术栈

## 2.1 总体选型原则

- Java 业务系统保持模块化单体，降低求职项目的部署和调试成本；Python AI 服务作为独立进程存在，不把整个业务拆成微服务。
- Java 8、Spring Boot 2.7.3 以及当前苍穹外卖已经使用的依赖，原则上保持原版本；新引入的依赖单独选择兼容版本并锁定。
- 管理端和用户端均为 PC 端 Vue 3 SPA，统一使用 JavaScript、Vue CLI 5、Webpack 5 和 Element Plus。
- 不引入 TypeScript、Vite、Vant、PWA 和移动端页面适配，先把个人熟悉的技术用扎实。
- AI 模型通过 Python LangChain 统一接入，Java 业务代码和浏览器不直接绑定某一家模型供应商。
- 浏览器只调用 Java 对外接口；Python 不直接修改 MySQL 中的订单、库存和购物车数据。

## 2.2 后端技术栈

| 分类 | 技术 | 用途与说明 |
| --- | --- | --- |
| 语言 | Java 8 | 与当前苍穹外卖项目一致，项目全程不使用高版本 Java 语法和 API |
| 核心框架 | Spring Boot 2.7.3 | 与当前根 `pom.xml` 完全一致 |
| Web | Spring MVC | REST API、文件上传、普通业务请求 |
| 流式输出 | Spring MVC `SseEmitter` | 将 Python AI 服务的事件转发给 PC 用户端，不引入 WebFlux |
| 安全 | JWT + 自定义拦截器 + 权限注解/AOP | 延续苍穹外卖的登录上下文，实现管理端、用户端隔离和 RBAC |
| 密码散列 | `spring-security-crypto`（版本由 Boot 2.7.3 管理） | 只使用 BCrypt 等密码工具，不引入完整 Security 过滤器链 |
| 数据访问 | MyBatis-Plus 3.5.17 | 简化单表 CRUD、条件查询、分页和公共字段处理，同时保留 Mapper XML |
| 数据库 | MySQL 8.0.x | 核心业务数据；开发、测试和演示环境统一大版本 |
| 缓存 | Redis 7.x | Token、验证码、热点缓存、幂等键、库存短锁 |
| 连接池 | Druid 1.2.1 | 与原项目版本一致 |
| 数据库脚本 | `sql/migration` 顺序 SQL 文件 | 先沿用容易理解的 SQL 脚本；Flyway 作为后续改善项 |
| API 文档 | Knife4j 3.0.2 | 与原项目一致，展示和调试 OpenAPI 接口 |
| 参数校验 | Bean Validation（`javax.validation`） | Spring Boot 2.7/Java 8 下的 DTO 字段校验 |
| 对象转换 | Spring BeanUtils + 手写转换 | 降低初期依赖和学习成本，复杂映射可后续引入 MapStruct |
| JSON | Jackson 2 + Fastjson 1.2.76 | 与 Spring Boot 2.7 和原项目保持一致 |
| 工具库 | Lombok 1.18.20、Commons Lang 2.6 | 与原项目版本一致 |
| 分页 | MyBatis-Plus PaginationInnerInterceptor | 新代码统一使用；不与 PageHelper 在同一 SQL 上叠加 |
| Excel | Apache POI 3.16 | 与原项目版本一致；用于药品和库存导入导出 |
| 日志 | SLF4J + Logback | 业务日志、traceId、脱敏日志 |
| 测试 | JUnit 5、Mockito、MockMvc | Spring Boot Starter Test 提供；数据库集成测试后续可加 Testcontainers |
| 构建 | Maven + Maven 多模块 | 与苍穹外卖的 `common`、`pojo`、`server` 结构一致 |

依赖兼容规则：原项目中的 Spring Boot 2.7.3、Lombok 1.18.20、Fastjson 1.2.76、Commons Lang 2.6、Druid 1.2.1、Knife4j 3.0.2、AspectJ 1.9.4、JJWT 0.9.1、JAXB 2.3.1、POI 3.16 保持不变。引入 MyBatis-Plus 后使用 Boot 2 对应的 `mybatis-plus-boot-starter`，不要再同时声明原 `mybatis-spring-boot-starter`，避免传递依赖版本冲突。原有复杂 SQL 可以原样使用 XML；通用 CRUD 使用 `BaseMapper`、`IService` 或自定义 Service。

PageHelper 1.3.0 可以为迁移来的旧报表 SQL 暂时保留，但新分页统一使用 MyBatis-Plus 分页插件；同一 `SqlSessionFactory` 中应检查插件顺序，同一查询绝不能同时套用两套分页。创建框架时先跑一组分页集成测试，如果存在冲突，则从新项目中移除 PageHelper，而不是牺牲查询正确性。

## 2.3 Python AI 服务技术栈

Java 和 Python 可以同时使用。它们不需要运行在同一个进程里：Java 继续作为主后端和唯一业务入口，Python 以独立 HTTP 服务运行。Java 通过 JSON/HTTP 调用 Python，流式场景使用 SSE；Python 中的 LangChain 工具再调用 Java 的受保护内部接口读取药品、说明书、安全规则和库存。

| 分类 | 技术 | 用途与说明 |
| --- | --- | --- |
| 语言 | Python 3.11 | 只用于 AI 服务，不影响 Java 8 后端 |
| Web 框架 | FastAPI + Uvicorn | 提供内部 JSON API、健康检查和 SSE 流 |
| Agent 框架 | LangChain 1.x | 模型适配、工具调用、结构化输出和流式事件；创建项目时锁定补丁版本 |
| 数据模型 | Pydantic 2.x | 校验 Java 与 Python 之间的请求、事件和最终推荐结构 |
| HTTP 客户端 | HTTPX | Python 工具调用 Java 内部接口，统一超时和连接池 |
| 模型 | 可配置供应商或本地模型 | 通过环境变量配置，不在前端或仓库中保存 Key |
| RAG | LangChain Retriever；MVP 先走 Java 关键词检索 | 第二阶段再接向量库，避免初版基础设施过重 |
| 测试 | pytest + pytest-asyncio | Agent 工作流、工具桩、结构化输出和安全回归测试 |
| 依赖管理 | `requirements.txt` 起步，可选 Poetry | 求职项目优先直观易启动，所有版本精确锁定 |

模型供应商暂不在本文档中写死。后续只需替换 Python 中的模型适配器，Java、数据库和两个 PC 前端无需跟随改造。

## 2.4 管理端技术栈

| 分类 | 技术 | 用途 |
| --- | --- | --- |
| 框架 | Vue 3 | 管理端 SPA |
| 语言 | JavaScript（ES6+） | 不使用 TypeScript；复杂对象可用 JSDoc 注释增强提示 |
| 构建工具 | Vue CLI 5.0.8 + Webpack 5 | `vue-cli-service serve/build`，不使用 Vite |
| 路由 | Vue Router 4 | 页面路由与路由守卫 |
| 状态管理 | Pinia 3 | 登录状态、权限、标签页和全局配置 |
| UI | Element Plus | 表格、表单、弹窗、分页、上传 |
| HTTP | Axios | API 请求与拦截器 |
| 图表 | ECharts | 工作台和数据统计 |
| 日期 | dayjs | 日期格式化 |
| CSS | Sass + CSS Variables | PC 布局、主题和常见桌面分辨率适配 |
| 校验 | Element Plus 表单规则 | 表单和复杂数据校验 |
| 测试 | Jest + Vue Test Utils | 与 Vue CLI 单元测试插件配合 |
| 代码质量 | ESLint + Prettier | 统一代码风格 |

## 2.5 用户端技术栈

| 分类 | 技术 | 用途 |
| --- | --- | --- |
| 框架 | Vue 3 + JavaScript | PC 商城 SPA，不制作移动端 H5 |
| 构建工具 | Vue CLI 5.0.8 + Webpack 5 | 与管理端统一，不使用 Vite |
| 状态管理 | Pinia | 用户、购物车、结算和 AI 会话状态 |
| UI | Element Plus | PC 商品列表、表单、地址、订单和弹窗组件 |
| 路由 | Vue Router 4 | 用户端页面路由 |
| HTTP | Axios | 普通请求 |
| AI 流式通信 | Fetch + ReadableStream | 接收 `POST` 接口返回的 SSE 事件；纯 JavaScript 即可实现 |
| 图表 | ECharts，可选 | 健康摘要或订单统计，不作为 MVP 必需项 |
| 测试 | Jest + Vue Test Utils | 用户端组件与交互测试 |

两个前端虽然技术栈一致，但不合并为一个工程：管理端强调表格、表单和权限；用户端强调商品浏览、购物车、订单和 AI 会话。用户端推荐以 `1200px` 左右内容区设计，商品列表和 AI 助手可使用左右分栏或独立 PC 页面，不实现底部移动导航、手势交互和小程序样式。

## 2.6 基础设施与开发工具

| 技术 | 用途 |
| --- | --- |
| Git + GitHub/Gitee | 版本管理和求职展示 |
| Docker Compose | 一键启动 MySQL、Redis、MinIO、Java 后端和 Python AI 服务 |
| Nginx | 两个 PC 前端静态文件、Java API 反向代理和 SSE 配置 |
| MinIO | 本地模拟对象存储，保存商品图和处方附件 |
| Apifox/Postman | 接口调试和场景测试 |
| IntelliJ IDEA | Java 开发 |
| VS Code | Vue 与 Python 开发 |
| GitHub Actions，可选 | 后端测试、前端构建和镜像构建 |

---

# 三、总体架构与工程结构

## 3.1 架构风格

项目采用“前后端分离 + Java 模块化单体 + Python AI 辅助服务”的架构：

```text
medicine-admin-vue3（PC）─┐
                          ├── Nginx ── medicine-server（Java 8 / Spring Boot 2.7.3）
medicine-user-vue3（PC）──┘                         │
                                                    ├── MySQL 8
                                                    ├── Redis
                                                    ├── MinIO
                                                    └── medicine-agent（Python / FastAPI / LangChain）
                                                              │                 │
                                                              │                 └── 大模型 API
                                                              └── Java 内部只读/草稿工具 API
```

商品、库存、订单、用户、支付和数据持久化仍运行在一个 Spring Boot 应用中，通过包边界、Service 接口和数据库表边界保持清晰职责。AI 编排放到 Python 独立进程，是因为用户明确希望使用 LangChain；这是一条技术边界，而不是把全部业务微服务化。

浏览器永远只访问 Java 对外 API。Java 负责登录身份、会话落库、限流和最终安全校验，再调用 Python；Python 负责提示词、模型、Agent 状态和工具编排，但不直接写订单、库存和购物车表。这样既能同时使用两种语言，也能保留苍穹外卖的 Java 主体结构。

## 3.2 与苍穹外卖的继承关系

保留的设计：

- Maven 父工程管理多个子模块。
- `common`、`pojo`、`server` 三模块结构。
- Controller、Service、Mapper 分层。
- DTO、Entity、VO 分离。
- MyBatis Mapper 接口与 XML，并在此基础上引入 MyBatis-Plus 简化通用 CRUD。
- 统一 `Result<T>`、`PageResult<T>`。
- JWT 登录上下文。
- AOP 公共字段自动填充。
- 全局异常处理。
- 管理端 `/admin/**` 和用户端 `/user/**` 接口空间。

需要调整或增加的部分：

- Vue 2 改为 Vue 3。
- Element UI 改为 Element Plus。
- Vuex 改为 Pinia。
- 两个前端继续使用 JavaScript；构建工具由原有 Webpack 思路升级为 Vue CLI 5 + Webpack 5，不使用 Vite。
- Spring Boot 固定为当前项目的 2.7.3，Java 固定为 8，不追求大版本升级。
- 保留 JWT 自定义拦截器和 `BaseContext` 思路，增加管理端/用户端隔离、权限注解与 AOP 校验。
- MD5 改为 BCrypt 或 Argon2。
- SQL 初始化整理为有序、可重复执行的版本脚本，Flyway 后续可选。
- Knife4j 保持 3.0.2，并补齐接口分组和注解。
- 新增 Python/FastAPI/LangChain AI 服务，Java 通过内部协议调用。
- 增加角色权限、审计日志、幂等和可观测性。

## 3.3 当前实现目录与后续目标

```text
D:\工作agent\medicine
├─ README.md
├─ AI药品外卖项目实现文档.md
├─ medicine-platform                       # 前后端项目代码
│  ├─ pom.xml
│  ├─ docker-compose.yml
│  ├─ contracts
│  │  └─ ai-chat.schema.json
│  ├─ medicine-common
│  │  └─ src/main/java/com/medicine/common
│  ├─ medicine-pojo
│  │  └─ src/main/java/com/medicine/pojo
│  │     ├─ dto
│  │     ├─ entity
│  │     ├─ query
│  │     └─ vo
│  ├─ medicine-server
│  │  └─ src
│  │     ├─ main/java/com/medicine
│  │     │  ├─ MedicineApplication.java
│  │     │  ├─ config
│  │     │  ├─ controller
│  │     │  │  ├─ admin
│  │     │  │  ├─ user
│  │     │  │  ├─ common
│  │     │  │  └─ internal
│  │     │  ├─ service
│  │     │  ├─ mapper
│  │     │  └─ client/ai
│  │     └─ main/resources
│  │        ├─ application.yml
│  │        ├─ application-dev.yml
│  │        ├─ mapper
│  │        └─ sql/migration
│  ├─ medicine-admin-vue3
│  │  └─ src
│  │     ├─ api
│  │     ├─ router
│  │     ├─ stores
│  │     ├─ styles
│  │     └─ views
│  └─ medicine-user-vue3
│     └─ src
│        ├─ api
│        ├─ router
│        ├─ stores
│        ├─ styles
│        └─ views
└─ medicine-agent                          # Agent 项目代码
   ├─ environment.yml                      # Conda 环境名 medicine
   ├─ requirements.txt
   ├─ .env.example
   ├─ tests
   └─ app
      ├─ main.py
      ├─ api
      ├─ agent
      │  ├─ workflow.py
      │  ├─ factory.py
      │  └─ schemas.py
      ├─ guardrails
      ├─ tools
      ├─ rag
      ├─ prompts
      ├─ clients
      │  └─ java_client.py
      ├─ model
      └─ core
```

截至 2026-08-31，`medicine-platform` 已不再是纯占位骨架：

- `medicine-pojo/entity` 已包含当前 16 张 MVP 表对应的 Lombok 实体类；
- `medicine-pojo/dto`、`medicine-pojo/vo` 已包含 16 组接口 DTO/VO 以及统一分页 `PageVO`；
- `medicine-server/mapper` 已包含基于 `BaseMapper` 的 MyBatis-Plus Mapper；
- `medicine-server/service` 和 `service/impl` 已包含基于 `IService`、`ServiceImpl` 的服务层；
- `medicine-server/controller/admin` 已为 16 类资源提供统一基础 CRUD；
- `sql/migration/V001__init_zysd_schema.sql` 是当前数据库结构的唯一可执行基线。

上图中的 `medicine-agent` 和更细的业务模块仍属于后续目标，不应据此判断当前已经实现。

## 3.4 后端请求处理链路

```text
HTTP 请求
  → traceId 过滤器
  → JWT 自定义拦截器 / 权限注解
  → Controller 参数绑定与校验
  → Service 业务规则与事务
  → Mapper / MyBatis-Plus / MyBatis XML
  → MySQL、Redis、MinIO；AI 请求另行调用 Python 服务
  → VO 转换
  → Result<T> 统一响应
  → 全局异常处理与审计日志
```

AI 请求的链路单独如下：

```text
PC 用户端
  → Java `/api/user/ai/**`（JWT、限流、保存用户消息）
  → Python `/internal/v1/agent/**`（LangChain 工作流）
  → 大模型请求工具调用
  → Python 调用 Java `/api/internal/ai/tools/**`
  → Java 查询 MyBatis-Plus/Mapper、执行确定性安全规则并返回结构化数据
  → Python 生成 Pydantic 结构化结果/SSE 事件
  → Java 再校验 SKU、OTC、库存与规则，落库并用 `SseEmitter` 转发
  → PC 用户端展示文字、警告和药品卡片
```

## 3.5 API 基础约定

- 管理端前缀：`/api/admin`
- 用户端前缀：`/api/user`
- 公共接口前缀：`/api/common`
- API 版本暂不放入 URL，通过文档和兼容策略管理；需要时再升级为 `/api/v1`。
- JSON 字段统一使用小驼峰命名。
- 时间统一使用 `yyyy-MM-dd HH:mm:ss`，数据库按应用时区保存。
- 金额使用 `DECIMAL` 和 Java `BigDecimal`，禁止使用浮点数。
- 分页参数统一为 `page`、`pageSize`，默认 1 和 10，最大 `pageSize` 为 100。
- 分页响应统一包含 `total`、`records`、`page`、`pageSize`。
- 新增成功返回资源 ID；删除成功允许返回空数据。
- 业务错误使用稳定错误码，同时使用正确的 HTTP 状态码。
- 创建订单、支付回调、退款等关键接口支持幂等键。

### 统一响应示例

```json
{
  "code": 1,
  "message": "success",
  "data": {},
  "traceId": "01J6...",
  "timestamp": "2026-08-30 12:00:00"
}
```

### 分页响应示例

```json
{
  "code": 1,
  "message": "success",
  "data": {
    "total": 120,
    "page": 1,
    "pageSize": 10,
    "records": []
  }
}
```

## 3.6 环境规划

| 环境 | 用途 | 配置原则 |
| --- | --- | --- |
| local | 本地开发 | Docker Compose、模拟支付、开发模型 Key |
| test | 自动化测试 | 独立 MySQL/Redis、Python 假模型与 Java/Python 契约测试 |
| staging | 演示预发布 | 接近生产配置、测试模型账户 |
| prod | 求职演示部署 | 密钥使用环境变量，关闭调试日志 |

---

# 四、需求分析

## 4.1 用户角色

| 角色 | 主要职责 |
| --- | --- |
| 超级管理员 | 系统配置、员工、角色权限、全部业务管理 |
| 商品运营 | 分类、品牌、药品、SKU、说明书和上下架管理 |
| 仓库人员 | 批次入库、库存调整、临期处理、出库复核 |
| 客服人员 | 查询订单、处理取消和退款、查看用户反馈 |
| 药师 | 可选；审核处方、查看安全检查、给出审核意见 |
| 普通用户 | 浏览药品、购物车、下单、地址、订单和 AI 咨询 |
| AI Agent | 问询、风险分级、检索药品、调用工具并生成候选建议 |

## 4.2 管理端需求

### 4.2.1 登录与账号安全

- 管理员使用用户名和密码登录。
- 密码使用 BCrypt 或 Argon2 哈希保存。
- 登录成功后签发短期 Access Token，Refresh Token 可选。
- 支持主动退出和 Token 失效。
- 连续登录失败达到阈值后短时锁定。
- 支持查看当前员工信息和修改密码。
- 管理员不能禁用自己的账号。
- 超级管理员账号至少保留一个，避免系统无管理员。

### 4.2.2 员工、角色与权限

- 新增、编辑、分页搜索、启用和禁用员工。
- 为员工分配一个或多个角色。
- 为角色分配菜单权限和接口权限。
- 管理端前端根据权限动态生成菜单和按钮。
- 后端必须再次校验权限，不能只依赖前端隐藏按钮。
- 对新增、修改、上下架、库存调整、订单状态变更记录操作日志。

### 4.2.3 药品分类管理

- 支持多级分类，MVP 可先限制为两级。
- 字段包括分类名称、父分类、排序、图标、描述和状态。
- 禁用分类后用户端不展示，但不自动删除历史数据。
- 有关联药品时禁止物理删除，建议使用逻辑删除。
- 分类名称在同一父级下唯一。

### 4.2.4 品牌管理

- 新增、编辑、查询、启用和禁用品牌。
- 支持品牌 Logo、中文名、英文名和简介。
- 有关联药品时禁止物理删除。

### 4.2.5 药品 SPU 管理

- 维护通用名、商品名、批准文号、生产企业、剂型、成分和 OTC/RX 类型。
- 维护适应症摘要、禁忌摘要、默认说明书和搜索关键词。
- 支持草稿、待上架、已上架、已下架状态。
- 批准文号全局唯一。
- 至少存在一个有效 SKU 时 SPU 才能上架。
- 支持按名称、分类、品牌、批准文号、药品类型、状态分页查询。
- 支持为药品设置症状标签，例如“头痛”“鼻塞”“咳嗽”。
- 支持多张图片并设置主图。

### 4.2.6 药品 SKU 管理

- 一个 SPU 可有多个规格 SKU。
- 维护规格文本、包装单位、条码、市场价、销售价、限购数量和状态。
- SKU 编码与条码唯一。
- 用户购买、购物车、库存和订单均关联 SKU。
- SKU 下架后不可新增购物车，但历史订单仍可正常展示快照。

### 4.2.7 说明书与安全规则

- 每个 SPU 至少维护一份有效说明书。
- 说明书包括适应症、用法用量、禁忌、不良反应、相互作用、特殊人群和储存方式。
- 支持版本号和生效状态，历史 AI 记录可以追溯当时使用的版本。
- 支持配置结构化安全规则：年龄限制、孕哺限制、过敏成分、疾病禁忌、成分重复和药物相互作用。
- 规则可设为阻断、警告或提示。

### 4.2.8 库存与批次

- 按 SKU 维护总可用库存、锁定库存和预警阈值。
- 按批次维护批号、生产日期、有效期、采购成本和可用数量。
- 支持采购入库、销售锁定、销售出库、订单取消释放、人工调整、报损和过期下架。
- 出库默认使用 FEFO。
- 过期批次不能销售。
- 临近有效期时在管理端工作台显示预警。
- 库存调整必须填写原因并记录操作人。
- 防止并发超卖，扣减操作必须带条件更新或使用乐观锁。

### 4.2.9 订单管理

- 支持按订单号、用户、手机号、订单状态和时间范围查询。
- 查看订单商品快照、地址、金额、支付、库存批次和状态记录。
- 支持接单、拣货、配送、完成、取消和退款等状态变更。
- 状态变更必须校验前置状态，禁止任意跳转。
- 支持订单备注和后台备注。
- 支持导出订单，可作为后续功能。

### 4.2.10 处方管理（可选）

- 用户购买 RX 药品时上传处方图片。
- 药师查看处方、处方药清单和用户基础信息。
- 药师可以通过、驳回或要求补充材料。
- 处方审核通过后才能继续结算处方药。
- 处方附件为私有文件，只有本人和授权员工可访问。

### 4.2.11 AI 运营与质检

- 查询 AI 会话、消息、风险等级和推荐药品。
- 查看模型版本、提示词版本、知识库版本和工具调用日志。
- 标记优质、错误或存在风险的回答。
- 查看用户点赞、点踩和反馈原因。
- 对错误回答记录人工纠正意见。
- 支持停用某一知识文档或安全规则后重新建立索引。

### 4.2.12 工作台与统计

- 今日订单数、成交金额、活跃用户、客单价。
- 待处理订单、配送中订单、退款订单。
- 在售药品、下架药品、缺货 SKU、临期批次数量。
- AI 会话数、推荐点击率、加购率、转人工率和风险拦截数。
- 热销药品排行和分类销售排行。

## 4.3 用户端需求

用户端是 PC 网页，不是手机 H5。整体采用顶部导航 + 居中内容区：商品列表页可以使用左侧筛选、右侧商品网格；结算页使用主内容 + 右侧金额摘要；AI 咨询页使用左侧会话列表、中间对话区、右侧药品候选/风险提示。MVP 以常见笔记本和桌面浏览器分辨率为验收范围，不设计移动端底部导航、手势操作和 PWA 安装。

### 4.3.1 注册登录

- 支持手机号 + 验证码登录；开发环境使用固定或控制台验证码。
- 可选支持账号密码登录，便于面试演示。
- 首次登录自动创建用户账号。
- 支持退出登录、注销演示账号和查看隐私设置。

### 4.3.2 首页

- 展示搜索框、轮播或活动位、药品分类、常用场景和推荐药品。
- 常用场景可包括感冒发热、咳嗽咽痛、肠胃不适、皮肤用药和止痛退热。
- 展示内容只读取已启用分类、已上架 SPU 和可售 SKU。
- 支持从首页直接进入 AI 咨询。

### 4.3.3 药品搜索与列表

- 按通用名、商品名、品牌、成分、症状标签进行关键词搜索。
- 支持分类、价格、品牌、OTC 类型和库存状态筛选。
- 支持综合、销量、价格排序。
- 搜索历史保存在本地或用户账号中，MVP 可只保存在前端。
- 无结果时提供进入 AI 咨询或查看相近关键词的入口。

### 4.3.4 药品详情

- 展示商品名、通用名、品牌、规格、价格、库存、主图和批准文号。
- 展示适应症摘要、用法用量、禁忌和完整说明书入口。
- 切换 SKU 时同步更新价格、库存和限购数量。
- 明确显示 OTC/RX 标识。
- 支持收藏作为后续功能。

### 4.3.5 购物车

- 添加、增加、减少、选择和删除 SKU。
- 同一用户同一 SKU 合并数量。
- 校验 SKU 是否上架、是否有库存、是否超过限购。
- 显示失效商品并允许一键清理。
- 金额由后端根据实时价格重新计算，不能信任前端金额。

### 4.3.6 地址管理

- 新增、编辑、删除和设置默认地址。
- 维护收货人、手机号、省市区、详细地址和标签。
- 删除地址不影响历史订单中的地址快照。

### 4.3.7 结算与订单

- 选择地址、商品、配送方式和备注。
- 提交前再次校验库存、价格、上下架状态和限购规则。
- 创建订单时锁定库存并生成唯一订单号。
- 支持模拟支付成功和支付失败。
- 支持查看全部、待付款、待接单、配送中、已完成和已取消订单。
- 待付款订单可继续支付或取消。
- 已支付未发货订单可申请取消，具体规则由后端决定。
- 订单详情展示状态时间线。

### 4.3.8 健康档案

- 用户可以选择性维护出生年份、性别、孕哺状态、过敏成分、慢性病和当前用药。
- AI 使用健康档案前应获得用户确认。
- 用户可以选择不保存，只在当前会话临时使用。
- 支持清空健康档案和 AI 历史记录。

### 4.3.9 AI 用药咨询

- 用户通过文字描述症状。
- Agent 主动追问年龄、持续时间、严重程度、过敏史和当前用药等必要信息。
- 识别红旗症状后停止商品推荐并给出就医建议。
- 普通场景下返回 0～3 个可售 OTC SKU 候选。
- 每个候选包含推荐理由、注意事项和说明书依据。
- 用户可查看药品详情或创建购物车草稿。
- 加入购物车前必须由用户明确点击确认。
- 用户可以点赞、点踩或提交文字反馈。
- 界面持续显示“AI 生成内容，仅供参考”。

## 4.4 AI Agent 功能需求

### 输入理解

- 识别症状、部位、持续时间、严重程度和伴随症状。
- 识别年龄、性别、孕哺状态、过敏史、慢性病和当前用药。
- 将自然语言整理成结构化症状评估对象。
- 缺少关键字段时生成追问，不直接推荐药品。

### 风险分级

- `SELF_CARE`：可进行自我护理和 OTC 候选推荐。
- `PHARMACIST`：建议咨询药师，AI 可提供一般信息但不直接加购。
- `DOCTOR`：建议尽快就医，不推荐具体药品。
- `URGENT`：建议立即急诊或求助紧急服务，终止推荐流程。

### 工具调用

- 查询药品目录。
- 查询某药品的有效说明书版本。
- 查询 SKU 价格和库存。
- 检查年龄、孕哺、过敏和疾病禁忌。
- 检查当前用药相互作用。
- 检查候选药品之间是否有重复成分。
- 创建只读购物车草稿。
- 转交药师或生成咨询摘要。

### 输出要求

- 输出必须符合 JSON Schema，再由后端转换为前端展示模型。
- 不允许返回数据库不存在的 `spuId` 或 `skuId`。
- 不允许把处方药作为直接购买候选。
- 不输出确定性诊断结论。
- 每条用药相关结论尽量关联说明书或知识文档 ID。
- 模型超时或结构化解析失败时返回可理解的降级提示。

## 4.5 非功能需求

### 安全性

- 管理端与用户端使用不同 Token 受众和权限声明。
- 密码安全哈希，密钥不进入 Git。
- 私有文件使用短期签名 URL 或后端鉴权下载。
- 敏感字段和 AI 对话日志进行脱敏。
- 所有后台写操作记录审计日志。
- 防止越权访问其他用户地址、订单、健康档案和会话。

### 性能

- 普通查询接口本地演示环境 P95 目标小于 500ms。
- AI 首字响应目标小于 3 秒，完整回答允许更长时间。
- 热门分类和药品详情允许 Redis 缓存。
- 商品列表必须分页，禁止无条件返回全量数据。

### 可用性

- AI 服务不可用时不影响普通购物流程。
- Redis 不可用时核心数据库业务应尽量可降级运行。
- 支付回调和库存扣减必须幂等。
- 服务启动时不得因为可选模型 Key 缺失而导致整个普通商城无法启动。

### 可维护性

- Controller 不直接操作 Mapper。
- 跨表写操作放在 Service 事务中。
- Entity 不直接作为复杂新增接口入参。
- API、数据库迁移和提示词均进行版本管理。
- 业务枚举禁止散落魔法数字。

---

# 五、核心业务流程

## 5.1 药品上架流程

```text
创建分类/品牌
  → 创建药品 SPU 草稿
  → 添加说明书和图片
  → 创建至少一个 SKU
  → 创建库存批次并入库
  → 校验必填信息、价格和库存
  → 上架 SPU/SKU
  → 清理商品缓存
```

## 5.2 OTC 下单流程

```text
用户浏览或 AI 推荐
  → 选择 SKU
  → 加入购物车
  → 进入结算页
  → 后端重新校验价格、库存、状态和限购
  → 创建订单并锁定库存
  → 模拟支付成功
  → 管理端接单
  → 按 FEFO 分配批次并出库
  → 配送
  → 完成订单
```

## 5.3 取消订单流程

```text
用户/管理员发起取消
  → 校验订单当前状态
  → 未支付：直接取消并释放锁定库存
  → 已支付未出库：创建退款记录并释放库存
  → 已出库：进入人工处理，不自动恢复可售库存
  → 写入订单状态日志
```

## 5.4 AI 咨询流程

```text
创建会话
  → 用户发送症状描述
  → 输入安全检查
  → 抽取结构化症状
  → 红旗症状规则检查
  → 信息不足则追问
  → 检索说明书和可售 OTC 药品
  → 调用禁忌/相互作用/重复成分工具
  → 生成结构化推荐
  → 服务端最终校验 SKU 和库存
  → 流式输出说明
  → 用户查看详情或确认加入购物车
  → 保存反馈与审计记录
```

## 5.5 处方药扩展流程

```text
购物车包含 RX SKU
  → 上传处方
  → 创建待审核记录
  → 药师审核处方和商品
  → 通过：允许结算
  → 驳回：说明原因并禁止购买
  → 审核行为写入不可变记录
```

---

# 六、数据库设计

## 6.1 数据库约定

- 数据库：`zysd`，MySQL 8，字符集 `utf8mb4`，排序规则 `utf8mb4_unicode_ci`。
- 主键：`BIGINT UNSIGNED`，使用数据库自增；如后续分布式化可切换雪花 ID。
- 金额：`DECIMAL(10,2)`；采购成本可使用 `DECIMAL(12,4)`。
- 时间：`DATETIME(3)`。
- 状态：`TINYINT` 或 `VARCHAR(32)`；跨模块长生命周期状态优先使用可读字符串。
- JSON：用于规则条件、模型结构化结果等不适合频繁关联查询的数据。
- 逻辑删除：核心主数据使用 `deleted`；日志、订单等业务凭证不物理删除。
- 乐观锁：库存、订单等并发数据使用 `version`。
- 审计字段：主数据通常包括 `create_time`、`update_time`、`create_user`、`update_user`。
- 索引：所有外键字段、状态 + 时间组合查询字段、唯一业务编号均建立索引。
- 本项目可以不强制创建所有数据库外键，但必须在 Service 中保证关联一致性；关键关系可增加外键。

## 6.2 表清单

当前 MVP 只落地 16 张核心表：

| 模块 | 已落地表名 |
| --- | --- |
| 后台员工 | `sys_employee` |
| 用户 | `user_account`、`user_address`、`user_health_profile` |
| 药品目录 | `drug_category`、`drug_brand`、`drug_spu`、`drug_sku`、`drug_instruction`、`drug_safety_rule` |
| 库存 | `inventory_stock` |
| 交易 | `shopping_cart`、`orders`、`order_item` |
| AI | `ai_conversation`、`ai_message` |

为避免在骨架阶段过度设计，当前采用以下合并策略：

- 员工角色使用 `sys_employee.role_code`，暂不拆角色、权限和关联表；
- 文件先保存 URL，暂不引入统一文件对象表；
- `inventory_stock` 保存 SKU 当前批次摘要，多批次 FEFO 在库存模块深化时再拆分；
- 支付、退款和配送摘要先保存在 `orders`，暂不建立独立流水表；
- AI 症状评估、风险分级和推荐结果先保存在 `ai_message.structured_content`；
- 操作日志、通知、RAG 知识库和处方能力暂缓落库。

以下 6.3～6.9 的详细表结构保留为长期演进参考，其中未出现在上述 16 张清单中的表均未创建。
当前实际字段、索引和外键以 `V001__init_zysd_schema.sql` 为准，新增能力必须通过新的顺序迁移脚本实现。

## 6.3 权限与系统表（长期目标参考）

### 6.3.1 `sys_employee` 员工表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 员工 ID |
| `name` | VARCHAR(50) | NOT NULL | 员工姓名 |
| `username` | VARCHAR(50) | NOT NULL, UNIQUE | 登录账号 |
| `password_hash` | VARCHAR(100) | NOT NULL | BCrypt/Argon2 密码摘要 |
| `phone` | VARCHAR(20) | NULL, UNIQUE | 手机号 |
| `email` | VARCHAR(100) | NULL | 邮箱 |
| `avatar_file_id` | BIGINT UNSIGNED | NULL | 头像文件 ID |
| `status` | TINYINT | NOT NULL, DEFAULT 1 | 0 禁用，1 启用，2 锁定 |
| `last_login_time` | DATETIME(3) | NULL | 最后登录时间 |
| `password_update_time` | DATETIME(3) | NULL | 最后修改密码时间 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 修改时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 创建员工 ID |
| `update_user` | BIGINT UNSIGNED | NULL | 修改员工 ID |
| `deleted` | TINYINT | NOT NULL, DEFAULT 0 | 逻辑删除标记 |

索引建议：`uk_employee_username(username)`、`uk_employee_phone(phone)`、`idx_employee_status(status)`。

### 6.3.2 `sys_role` 角色表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 角色 ID |
| `code` | VARCHAR(50) | NOT NULL, UNIQUE | 角色编码，如 `SUPER_ADMIN` |
| `name` | VARCHAR(50) | NOT NULL | 角色名称 |
| `description` | VARCHAR(255) | NULL | 角色说明 |
| `data_scope` | VARCHAR(20) | DEFAULT `ALL` | 数据范围，预留字段 |
| `status` | TINYINT | DEFAULT 1 | 0 禁用，1 启用 |
| `sort` | INT | DEFAULT 0 | 排序 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 修改时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 创建员工 ID |
| `update_user` | BIGINT UNSIGNED | NULL | 修改员工 ID |
| `deleted` | TINYINT | DEFAULT 0 | 逻辑删除 |

### 6.3.3 `sys_permission` 权限表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 权限 ID |
| `parent_id` | BIGINT UNSIGNED | DEFAULT 0 | 父权限 ID |
| `type` | VARCHAR(20) | NOT NULL | `MENU`、`BUTTON`、`API` |
| `name` | VARCHAR(50) | NOT NULL | 权限名称 |
| `code` | VARCHAR(100) | NOT NULL, UNIQUE | 权限编码，如 `drug:spu:update` |
| `route_path` | VARCHAR(200) | NULL | 前端路由 |
| `component` | VARCHAR(200) | NULL | 前端组件路径 |
| `api_pattern` | VARCHAR(255) | NULL | API 路径模式 |
| `http_method` | VARCHAR(10) | NULL | API 请求方法 |
| `icon` | VARCHAR(50) | NULL | 菜单图标 |
| `sort` | INT | DEFAULT 0 | 排序 |
| `visible` | TINYINT | DEFAULT 1 | 是否显示菜单 |
| `status` | TINYINT | DEFAULT 1 | 是否启用 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 修改时间 |

索引建议：`idx_permission_parent(parent_id, sort)`、`uk_permission_code(code)`。

### 6.3.4 `sys_employee_role` 员工角色关联表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 主键 |
| `employee_id` | BIGINT UNSIGNED | NOT NULL | 员工 ID |
| `role_id` | BIGINT UNSIGNED | NOT NULL | 角色 ID |
| `create_time` | DATETIME(3) | NOT NULL | 分配时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 分配人 |

唯一约束：`uk_employee_role(employee_id, role_id)`。

### 6.3.5 `sys_role_permission` 角色权限关联表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 主键 |
| `role_id` | BIGINT UNSIGNED | NOT NULL | 角色 ID |
| `permission_id` | BIGINT UNSIGNED | NOT NULL | 权限 ID |
| `create_time` | DATETIME(3) | NOT NULL | 分配时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 分配人 |

唯一约束：`uk_role_permission(role_id, permission_id)`。

### 6.3.6 `sys_operation_log` 后台操作日志表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 日志 ID |
| `trace_id` | VARCHAR(64) | NOT NULL | 请求链路 ID |
| `employee_id` | BIGINT UNSIGNED | NULL | 操作员工 ID |
| `employee_name` | VARCHAR(50) | NULL | 员工姓名快照 |
| `module` | VARCHAR(50) | NOT NULL | 业务模块 |
| `operation` | VARCHAR(100) | NOT NULL | 操作说明 |
| `request_method` | VARCHAR(10) | NOT NULL | HTTP 方法 |
| `request_uri` | VARCHAR(255) | NOT NULL | 请求地址 |
| `request_params` | JSON | NULL | 脱敏后的请求参数 |
| `result_code` | VARCHAR(50) | NULL | 业务结果码 |
| `ip_address` | VARCHAR(64) | NULL | 客户端 IP |
| `user_agent` | VARCHAR(500) | NULL | 浏览器标识 |
| `duration_ms` | BIGINT | NULL | 耗时毫秒数 |
| `success` | TINYINT | NOT NULL | 0 失败，1 成功 |
| `error_message` | VARCHAR(1000) | NULL | 脱敏后的异常摘要 |
| `create_time` | DATETIME(3) | NOT NULL | 操作时间 |

索引建议：`idx_operation_employee_time(employee_id, create_time)`、`idx_operation_module_time(module, create_time)`、`idx_operation_trace(trace_id)`。

### 6.3.7 `sys_config` 系统配置表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 配置 ID |
| `config_key` | VARCHAR(100) | NOT NULL, UNIQUE | 配置键 |
| `config_value` | TEXT | NULL | 配置值，不保存真正密钥 |
| `value_type` | VARCHAR(20) | DEFAULT `STRING` | STRING、NUMBER、BOOLEAN、JSON |
| `group_key` | VARCHAR(50) | DEFAULT `DEFAULT` | 配置分组 |
| `description` | VARCHAR(255) | NULL | 配置说明 |
| `status` | TINYINT | DEFAULT 1 | 是否启用 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 修改时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 创建员工 |
| `update_user` | BIGINT UNSIGNED | NULL | 修改员工 |

说明：模型 API Key、JWT 密钥、数据库密码只使用环境变量或 Secret 管理，不写入此表。

### 6.3.8 `file_object` 文件对象表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 文件 ID |
| `storage_provider` | VARCHAR(20) | NOT NULL | LOCAL、MINIO、OSS、COS |
| `bucket_name` | VARCHAR(100) | NULL | 存储桶 |
| `object_key` | VARCHAR(500) | NOT NULL | 对象路径 |
| `original_name` | VARCHAR(255) | NOT NULL | 原始文件名 |
| `extension` | VARCHAR(20) | NULL | 扩展名 |
| `content_type` | VARCHAR(100) | NOT NULL | MIME 类型 |
| `file_size` | BIGINT UNSIGNED | NOT NULL | 文件字节数 |
| `sha256` | CHAR(64) | NULL | 文件哈希 |
| `access_level` | VARCHAR(20) | DEFAULT `PUBLIC` | PUBLIC、PRIVATE |
| `uploader_type` | VARCHAR(20) | NOT NULL | EMPLOYEE、USER、SYSTEM |
| `uploader_id` | BIGINT UNSIGNED | NULL | 上传者 ID |
| `status` | TINYINT | DEFAULT 1 | 0 待绑定，1 有效，2 已删除 |
| `create_time` | DATETIME(3) | NOT NULL | 上传时间 |
| `update_time` | DATETIME(3) | NOT NULL | 更新时间 |

唯一约束：`uk_file_object(storage_provider, bucket_name, object_key)`。定时任务清理超过指定时间仍为“待绑定”的孤儿文件。

## 6.4 用户表

### 6.4.1 `user_account` 用户账号表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 用户 ID |
| `phone` | VARCHAR(20) | NOT NULL, UNIQUE | 登录手机号 |
| `password_hash` | VARCHAR(100) | NULL | 密码摘要，验证码登录用户可为空 |
| `wechat_openid` | VARCHAR(64) | NULL, UNIQUE | 微信标识，预留 |
| `nickname` | VARCHAR(50) | NULL | 昵称 |
| `avatar_file_id` | BIGINT UNSIGNED | NULL | 头像文件 ID |
| `gender` | TINYINT | DEFAULT 0 | 0 未知，1 男，2 女 |
| `birthday` | DATE | NULL | 出生日期 |
| `status` | TINYINT | DEFAULT 1 | 0 禁用，1 正常，2 注销 |
| `last_login_time` | DATETIME(3) | NULL | 最后登录时间 |
| `create_time` | DATETIME(3) | NOT NULL | 注册时间 |
| `update_time` | DATETIME(3) | NOT NULL | 更新时间 |
| `deleted` | TINYINT | DEFAULT 0 | 逻辑删除 |

### 6.4.2 `user_address` 用户地址表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 地址 ID |
| `user_id` | BIGINT UNSIGNED | NOT NULL | 用户 ID |
| `consignee` | VARCHAR(50) | NOT NULL | 收货人 |
| `phone` | VARCHAR(20) | NOT NULL | 联系电话 |
| `province_code` | VARCHAR(20) | NULL | 省编码 |
| `province_name` | VARCHAR(50) | NOT NULL | 省名称 |
| `city_code` | VARCHAR(20) | NULL | 市编码 |
| `city_name` | VARCHAR(50) | NOT NULL | 市名称 |
| `district_code` | VARCHAR(20) | NULL | 区县编码 |
| `district_name` | VARCHAR(50) | NOT NULL | 区县名称 |
| `detail` | VARCHAR(255) | NOT NULL | 详细地址 |
| `longitude` | DECIMAL(10,7) | NULL | 经度，预留 |
| `latitude` | DECIMAL(10,7) | NULL | 纬度，预留 |
| `label` | VARCHAR(30) | NULL | 家、公司等标签 |
| `is_default` | TINYINT | DEFAULT 0 | 是否默认地址 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 修改时间 |
| `deleted` | TINYINT | DEFAULT 0 | 逻辑删除 |

索引建议：`idx_address_user(user_id, deleted)`。Service 保证同一用户最多只有一个默认地址。

### 6.4.3 `user_health_profile` 用户健康档案表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 档案 ID |
| `user_id` | BIGINT UNSIGNED | NOT NULL, UNIQUE | 用户 ID |
| `birth_year` | SMALLINT | NULL | 出生年份 |
| `gender` | TINYINT | DEFAULT 0 | 0 未知，1 男，2 女 |
| `pregnancy_status` | VARCHAR(20) | DEFAULT `UNKNOWN` | NONE、PREGNANT、BREASTFEEDING、UNKNOWN |
| `allergy_ingredients` | JSON | NULL | 过敏成分列表 |
| `chronic_diseases` | JSON | NULL | 慢性病列表 |
| `current_medications` | JSON | NULL | 当前用药列表 |
| `other_notes` | VARCHAR(1000) | NULL | 用户补充说明 |
| `allow_ai_use` | TINYINT | DEFAULT 0 | 是否允许 AI 默认读取 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 修改时间 |
| `version` | INT | DEFAULT 0 | 乐观锁版本 |

说明：此表作为项目工程展示使用。接口日志不得打印完整健康档案。

### 6.4.4 `user_consent_record` 用户授权记录表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 记录 ID |
| `user_id` | BIGINT UNSIGNED | NOT NULL | 用户 ID |
| `consent_type` | VARCHAR(50) | NOT NULL | PRIVACY、HEALTH_PROFILE、AI_CONSULT、MODEL_TRANSFER 等 |
| `policy_version` | VARCHAR(30) | NOT NULL | 协议版本 |
| `granted` | TINYINT | NOT NULL | 0 拒绝/撤回，1 同意 |
| `client_ip` | VARCHAR(64) | NULL | 操作 IP |
| `user_agent` | VARCHAR(500) | NULL | 客户端信息 |
| `create_time` | DATETIME(3) | NOT NULL | 操作时间 |

索引建议：`idx_consent_user_type_time(user_id, consent_type, create_time)`。

## 6.5 药品目录表

### 6.5.1 `drug_category` 药品分类表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 分类 ID |
| `parent_id` | BIGINT UNSIGNED | DEFAULT 0 | 父分类 ID |
| `name` | VARCHAR(50) | NOT NULL | 分类名称 |
| `code` | VARCHAR(50) | NOT NULL, UNIQUE | 分类编码 |
| `icon_file_id` | BIGINT UNSIGNED | NULL | 图标文件 ID |
| `description` | VARCHAR(255) | NULL | 分类描述 |
| `sort` | INT | DEFAULT 0 | 排序 |
| `status` | TINYINT | DEFAULT 0 | 0 禁用，1 启用 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 修改时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 创建员工 |
| `update_user` | BIGINT UNSIGNED | NULL | 修改员工 |
| `deleted` | TINYINT | DEFAULT 0 | 逻辑删除 |

唯一约束建议：`uk_category_parent_name(parent_id, name, deleted)`。

### 6.5.2 `drug_brand` 药品品牌表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 品牌 ID |
| `name` | VARCHAR(100) | NOT NULL, UNIQUE | 中文品牌名 |
| `english_name` | VARCHAR(100) | NULL | 英文品牌名 |
| `logo_file_id` | BIGINT UNSIGNED | NULL | Logo 文件 ID |
| `description` | VARCHAR(500) | NULL | 品牌简介 |
| `sort` | INT | DEFAULT 0 | 排序 |
| `status` | TINYINT | DEFAULT 1 | 0 禁用，1 启用 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 修改时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 创建员工 |
| `update_user` | BIGINT UNSIGNED | NULL | 修改员工 |
| `deleted` | TINYINT | DEFAULT 0 | 逻辑删除 |

### 6.5.3 `drug_spu` 药品 SPU 表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | SPU ID |
| `spu_code` | VARCHAR(50) | NOT NULL, UNIQUE | 内部 SPU 编码 |
| `generic_name` | VARCHAR(100) | NOT NULL | 药品通用名 |
| `trade_name` | VARCHAR(100) | NULL | 商品名 |
| `brand_id` | BIGINT UNSIGNED | NULL | 品牌 ID |
| `category_id` | BIGINT UNSIGNED | NOT NULL | 分类 ID |
| `approval_number` | VARCHAR(100) | NOT NULL, UNIQUE | 批准文号 |
| `manufacturer` | VARCHAR(200) | NOT NULL | 生产企业 |
| `drug_type` | VARCHAR(20) | NOT NULL | OTC_A、OTC_B、RX |
| `dosage_form` | VARCHAR(50) | NOT NULL | 片剂、胶囊、颗粒剂等 |
| `active_ingredients` | JSON | NOT NULL | 主要成分结构化列表 |
| `indications_summary` | VARCHAR(1000) | NULL | 适应症摘要 |
| `contraindications_summary` | VARCHAR(1000) | NULL | 禁忌摘要 |
| `storage_condition` | VARCHAR(255) | NULL | 储存条件 |
| `search_keywords` | VARCHAR(500) | NULL | 搜索关键词 |
| `status` | VARCHAR(20) | DEFAULT `DRAFT` | DRAFT、ON_SALE、OFF_SALE |
| `sort` | INT | DEFAULT 0 | 展示排序 |
| `sales_count` | BIGINT | DEFAULT 0 | 销量冗余统计 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 修改时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 创建员工 |
| `update_user` | BIGINT UNSIGNED | NULL | 修改员工 |
| `deleted` | TINYINT | DEFAULT 0 | 逻辑删除 |
| `version` | INT | DEFAULT 0 | 乐观锁版本 |

索引建议：`idx_spu_category_status(category_id, status)`、`idx_spu_brand(brand_id)`、`idx_spu_generic_name(generic_name)`。如需要更强中文搜索，后续接入 Elasticsearch/OpenSearch。

### 6.5.4 `drug_sku` 药品 SKU 表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | SKU ID |
| `spu_id` | BIGINT UNSIGNED | NOT NULL | 所属 SPU |
| `sku_code` | VARCHAR(50) | NOT NULL, UNIQUE | 内部 SKU 编码 |
| `barcode` | VARCHAR(50) | NULL, UNIQUE | 商品条码 |
| `specification` | VARCHAR(200) | NOT NULL | 规格，如 0.3g×20 粒 |
| `package_unit` | VARCHAR(20) | NOT NULL | 盒、瓶、袋等 |
| `sale_price` | DECIMAL(10,2) | NOT NULL | 销售价 |
| `market_price` | DECIMAL(10,2) | NULL | 划线价 |
| `min_purchase_quantity` | INT | DEFAULT 1 | 最小购买数量 |
| `max_purchase_quantity` | INT | DEFAULT 99 | 单次限购数量 |
| `weight_grams` | INT | NULL | 重量，配送预留 |
| `status` | TINYINT | DEFAULT 0 | 0 下架，1 上架 |
| `sort` | INT | DEFAULT 0 | 排序 |
| `sales_count` | BIGINT | DEFAULT 0 | 销量冗余 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 修改时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 创建员工 |
| `update_user` | BIGINT UNSIGNED | NULL | 修改员工 |
| `deleted` | TINYINT | DEFAULT 0 | 逻辑删除 |
| `version` | INT | DEFAULT 0 | 乐观锁版本 |

索引建议：`idx_sku_spu_status(spu_id, status)`。

### 6.5.5 `drug_image` 药品图片关联表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 主键 |
| `spu_id` | BIGINT UNSIGNED | NOT NULL | SPU ID |
| `sku_id` | BIGINT UNSIGNED | NULL | 指定 SKU，为空表示 SPU 通用图片 |
| `file_id` | BIGINT UNSIGNED | NOT NULL | 文件 ID |
| `image_type` | VARCHAR(20) | DEFAULT `DETAIL` | MAIN、DETAIL、INSTRUCTION |
| `sort` | INT | DEFAULT 0 | 图片排序 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 上传员工 |

约束：一个 SPU 最多一张启用的 `MAIN` 主图，由 Service 保证。

### 6.5.6 `drug_instruction` 药品说明书版本表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 说明书 ID |
| `spu_id` | BIGINT UNSIGNED | NOT NULL | SPU ID |
| `version_no` | VARCHAR(30) | NOT NULL | 版本号 |
| `source_name` | VARCHAR(200) | NULL | 来源名称 |
| `source_url` | VARCHAR(500) | NULL | 来源链接 |
| `indications` | TEXT | NULL | 适应症 |
| `dosage` | TEXT | NULL | 用法用量 |
| `contraindications` | TEXT | NULL | 禁忌 |
| `adverse_reactions` | TEXT | NULL | 不良反应 |
| `interactions` | TEXT | NULL | 药物相互作用 |
| `precautions` | TEXT | NULL | 注意事项 |
| `special_populations` | TEXT | NULL | 儿童、老人、孕哺等 |
| `storage` | TEXT | NULL | 储存方式 |
| `full_text` | LONGTEXT | NULL | 说明书全文 |
| `structured_content` | JSON | NULL | AI/RAG 使用的结构化内容 |
| `effective_status` | TINYINT | DEFAULT 0 | 0 草稿，1 当前有效，2 历史版本 |
| `effective_time` | DATETIME(3) | NULL | 生效时间 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 修改时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 创建员工 |
| `update_user` | BIGINT UNSIGNED | NULL | 修改员工 |

唯一约束：`uk_instruction_spu_version(spu_id, version_no)`。同一 SPU 只能有一个当前有效版本。

### 6.5.7 `drug_tag` 药品标签表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 标签 ID |
| `name` | VARCHAR(50) | NOT NULL, UNIQUE | 标签名称，如“头痛” |
| `tag_type` | VARCHAR(20) | DEFAULT `SYMPTOM` | SYMPTOM、SCENE、INGREDIENT、OTHER |
| `description` | VARCHAR(255) | NULL | 标签说明 |
| `status` | TINYINT | DEFAULT 1 | 是否启用 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 修改时间 |

### 6.5.8 `drug_spu_tag` 药品标签关联表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 主键 |
| `spu_id` | BIGINT UNSIGNED | NOT NULL | SPU ID |
| `tag_id` | BIGINT UNSIGNED | NOT NULL | 标签 ID |
| `weight` | DECIMAL(5,2) | DEFAULT 1.00 | 搜索或召回权重 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 操作员工 |

唯一约束：`uk_spu_tag(spu_id, tag_id)`。

### 6.5.9 `drug_safety_rule` 药品安全规则表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 规则 ID |
| `rule_code` | VARCHAR(80) | NOT NULL, UNIQUE | 规则编码 |
| `rule_name` | VARCHAR(100) | NOT NULL | 规则名称 |
| `rule_type` | VARCHAR(30) | NOT NULL | AGE、PREGNANCY、ALLERGY、DISEASE、INTERACTION、DUPLICATE |
| `scope_type` | VARCHAR(20) | NOT NULL | GLOBAL、SPU、INGREDIENT、TAG |
| `target_id` | BIGINT UNSIGNED | NULL | SPU 或标签 ID |
| `target_ingredient` | VARCHAR(200) | NULL | 目标成分 |
| `condition_json` | JSON | NOT NULL | 触发条件 |
| `action_level` | VARCHAR(20) | NOT NULL | BLOCK、WARN、INFO |
| `message_template` | VARCHAR(1000) | NOT NULL | 命中提示 |
| `priority` | INT | DEFAULT 100 | 执行优先级，越小越优先 |
| `status` | TINYINT | DEFAULT 1 | 是否启用 |
| `rule_version` | VARCHAR(30) | NOT NULL | 规则版本 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 修改时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 创建员工 |
| `update_user` | BIGINT UNSIGNED | NULL | 修改员工 |

索引建议：`idx_safety_rule_type_status(rule_type, status, priority)`、`idx_safety_rule_target(scope_type, target_id)`。

## 6.6 库存表

### 6.6.1 `inventory_stock` SKU 汇总库存表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 主键 |
| `sku_id` | BIGINT UNSIGNED | NOT NULL, UNIQUE | SKU ID |
| `total_quantity` | INT | DEFAULT 0 | 合格库存总数 |
| `available_quantity` | INT | DEFAULT 0 | 可售库存 |
| `locked_quantity` | INT | DEFAULT 0 | 订单锁定库存 |
| `damaged_quantity` | INT | DEFAULT 0 | 报损库存 |
| `expired_quantity` | INT | DEFAULT 0 | 过期库存 |
| `warning_threshold` | INT | DEFAULT 10 | 缺货预警阈值 |
| `version` | INT | DEFAULT 0 | 乐观锁版本 |
| `update_time` | DATETIME(3) | NOT NULL | 更新时间 |

约束：所有数量不得小于 0；正常情况下 `total_quantity = available_quantity + locked_quantity`，报损和过期数量单独统计。扣减使用 `available_quantity >= requested` 的条件更新。

### 6.6.2 `inventory_batch` 库存批次表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 批次库存 ID |
| `sku_id` | BIGINT UNSIGNED | NOT NULL | SKU ID |
| `batch_no` | VARCHAR(100) | NOT NULL | 生产批号 |
| `production_date` | DATE | NULL | 生产日期 |
| `expiry_date` | DATE | NOT NULL | 有效期 |
| `purchase_price` | DECIMAL(12,4) | NULL | 采购成本 |
| `received_quantity` | INT | NOT NULL | 入库总数 |
| `available_quantity` | INT | DEFAULT 0 | 当前可售数量 |
| `locked_quantity` | INT | DEFAULT 0 | 锁定数量 |
| `supplier_name` | VARCHAR(200) | NULL | 供应商名称 |
| `warehouse_location` | VARCHAR(100) | NULL | 库位 |
| `status` | VARCHAR(20) | DEFAULT `NORMAL` | NORMAL、NEAR_EXPIRY、EXPIRED、RECALLED、DEPLETED |
| `version` | INT | DEFAULT 0 | 乐观锁版本 |
| `create_time` | DATETIME(3) | NOT NULL | 入库时间 |
| `update_time` | DATETIME(3) | NOT NULL | 更新时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 入库员工 |
| `update_user` | BIGINT UNSIGNED | NULL | 修改员工 |

唯一约束建议：`uk_batch_sku_no(sku_id, batch_no)`；索引：`idx_batch_sku_expiry(sku_id, status, expiry_date)`，用于 FEFO 查询。

### 6.6.3 `inventory_transaction` 库存流水表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 流水 ID |
| `transaction_no` | VARCHAR(64) | NOT NULL, UNIQUE | 流水编号 |
| `sku_id` | BIGINT UNSIGNED | NOT NULL | SKU ID |
| `batch_id` | BIGINT UNSIGNED | NULL | 批次 ID |
| `transaction_type` | VARCHAR(30) | NOT NULL | INBOUND、LOCK、UNLOCK、OUTBOUND、ADJUST、DAMAGE、EXPIRE、RETURN |
| `quantity` | INT | NOT NULL | 变动数量，使用带符号值 |
| `before_quantity` | INT | NOT NULL | 变动前可用数量 |
| `after_quantity` | INT | NOT NULL | 变动后可用数量 |
| `reference_type` | VARCHAR(30) | NULL | ORDER、REFUND、MANUAL、TASK 等 |
| `reference_id` | BIGINT UNSIGNED | NULL | 关联业务 ID |
| `reason` | VARCHAR(500) | NULL | 原因 |
| `operator_type` | VARCHAR(20) | NOT NULL | EMPLOYEE、USER、SYSTEM |
| `operator_id` | BIGINT UNSIGNED | NULL | 操作人 ID |
| `create_time` | DATETIME(3) | NOT NULL | 发生时间 |

索引建议：`idx_stock_tx_sku_time(sku_id, create_time)`、`idx_stock_tx_reference(reference_type, reference_id)`。

## 6.7 购物车、订单与履约表

### 6.7.1 `shopping_cart` 购物车表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 购物车项 ID |
| `user_id` | BIGINT UNSIGNED | NOT NULL | 用户 ID |
| `sku_id` | BIGINT UNSIGNED | NOT NULL | SKU ID |
| `quantity` | INT | NOT NULL, DEFAULT 1 | 数量 |
| `selected` | TINYINT | DEFAULT 1 | 是否选中结算 |
| `source` | VARCHAR(20) | DEFAULT `MANUAL` | MANUAL、AI |
| `recommendation_item_id` | BIGINT UNSIGNED | NULL | AI 推荐明细 ID |
| `create_time` | DATETIME(3) | NOT NULL | 加购时间 |
| `update_time` | DATETIME(3) | NOT NULL | 更新时间 |

唯一约束：`uk_cart_user_sku(user_id, sku_id)`。价格和商品名称不在购物车表冗余，以实时商品数据为准。

### 6.7.2 `orders` 订单主表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 订单 ID |
| `order_no` | VARCHAR(64) | NOT NULL, UNIQUE | 订单号 |
| `user_id` | BIGINT UNSIGNED | NOT NULL | 下单用户 |
| `status` | VARCHAR(30) | NOT NULL | PENDING_PAYMENT、PAID、CONFIRMED、PICKING、DELIVERING、COMPLETED、CANCELLED、REFUNDING、REFUNDED |
| `pay_status` | VARCHAR(20) | DEFAULT `UNPAID` | UNPAID、PAID、PART_REFUNDED、REFUNDED |
| `prescription_status` | VARCHAR(20) | DEFAULT `NOT_REQUIRED` | NOT_REQUIRED、PENDING、APPROVED、REJECTED |
| `address_id` | BIGINT UNSIGNED | NULL | 用户地址 ID，仅追溯来源 |
| `consignee` | VARCHAR(50) | NOT NULL | 收货人快照 |
| `phone` | VARCHAR(20) | NOT NULL | 手机号快照 |
| `address_snapshot` | VARCHAR(500) | NOT NULL | 完整地址快照 |
| `item_amount` | DECIMAL(10,2) | NOT NULL | 商品原始合计 |
| `delivery_fee` | DECIMAL(10,2) | DEFAULT 0.00 | 配送费 |
| `discount_amount` | DECIMAL(10,2) | DEFAULT 0.00 | 优惠金额 |
| `payable_amount` | DECIMAL(10,2) | NOT NULL | 应付金额 |
| `paid_amount` | DECIMAL(10,2) | DEFAULT 0.00 | 实付金额 |
| `pay_method` | VARCHAR(20) | NULL | MOCK、WECHAT、ALIPAY |
| `delivery_type` | VARCHAR(20) | DEFAULT `IMMEDIATE` | IMMEDIATE、SCHEDULED |
| `scheduled_delivery_time` | DATETIME(3) | NULL | 预约配送时间 |
| `user_remark` | VARCHAR(500) | NULL | 用户备注 |
| `admin_remark` | VARCHAR(500) | NULL | 后台备注 |
| `idempotency_key` | VARCHAR(100) | NULL | 下单幂等键 |
| `order_time` | DATETIME(3) | NOT NULL | 下单时间 |
| `expire_time` | DATETIME(3) | NULL | 待支付过期时间 |
| `payment_time` | DATETIME(3) | NULL | 支付时间 |
| `complete_time` | DATETIME(3) | NULL | 完成时间 |
| `cancel_time` | DATETIME(3) | NULL | 取消时间 |
| `cancel_reason` | VARCHAR(500) | NULL | 取消原因 |
| `version` | INT | DEFAULT 0 | 乐观锁版本 |
| `update_time` | DATETIME(3) | NOT NULL | 更新时间 |

索引建议：`idx_order_user_time(user_id, order_time)`、`idx_order_status_time(status, order_time)`、`uk_order_idempotency(user_id, idempotency_key)`。

### 6.7.3 `order_item` 订单商品明细表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 明细 ID |
| `order_id` | BIGINT UNSIGNED | NOT NULL | 订单 ID |
| `spu_id` | BIGINT UNSIGNED | NOT NULL | SPU ID |
| `sku_id` | BIGINT UNSIGNED | NOT NULL | SKU ID |
| `spu_name` | VARCHAR(200) | NOT NULL | 药品名称快照 |
| `sku_specification` | VARCHAR(200) | NOT NULL | 规格快照 |
| `approval_number` | VARCHAR(100) | NULL | 批准文号快照 |
| `manufacturer` | VARCHAR(200) | NULL | 生产企业快照 |
| `drug_type` | VARCHAR(20) | NOT NULL | OTC_A、OTC_B、RX 快照 |
| `image_url` | VARCHAR(500) | NULL | 主图 URL 快照 |
| `unit_price` | DECIMAL(10,2) | NOT NULL | 下单单价 |
| `quantity` | INT | NOT NULL | 购买数量 |
| `subtotal_amount` | DECIMAL(10,2) | NOT NULL | 小计金额 |
| `recommendation_item_id` | BIGINT UNSIGNED | NULL | AI 推荐来源 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |

索引建议：`idx_order_item_order(order_id)`、`idx_order_item_sku(sku_id)`。

### 6.7.4 `order_status_log` 订单状态日志表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 日志 ID |
| `order_id` | BIGINT UNSIGNED | NOT NULL | 订单 ID |
| `from_status` | VARCHAR(30) | NULL | 原状态 |
| `to_status` | VARCHAR(30) | NOT NULL | 新状态 |
| `operator_type` | VARCHAR(20) | NOT NULL | USER、EMPLOYEE、SYSTEM、PAYMENT |
| `operator_id` | BIGINT UNSIGNED | NULL | 操作者 ID |
| `reason` | VARCHAR(500) | NULL | 状态变更原因 |
| `create_time` | DATETIME(3) | NOT NULL | 变更时间 |

索引建议：`idx_order_status_log(order_id, create_time)`。

### 6.7.5 `payment_record` 支付记录表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 支付记录 ID |
| `payment_no` | VARCHAR(64) | NOT NULL, UNIQUE | 内部支付单号 |
| `order_id` | BIGINT UNSIGNED | NOT NULL | 订单 ID |
| `channel` | VARCHAR(20) | NOT NULL | MOCK、WECHAT、ALIPAY |
| `channel_transaction_no` | VARCHAR(100) | NULL | 渠道交易号 |
| `amount` | DECIMAL(10,2) | NOT NULL | 支付金额 |
| `status` | VARCHAR(20) | NOT NULL | INIT、SUCCESS、FAILED、CLOSED |
| `request_payload` | JSON | NULL | 脱敏请求摘要 |
| `callback_payload` | JSON | NULL | 脱敏回调摘要 |
| `paid_time` | DATETIME(3) | NULL | 成功时间 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 更新时间 |

索引建议：`idx_payment_order(order_id)`、`uk_payment_channel_tx(channel, channel_transaction_no)`。

### 6.7.6 `refund_record` 退款记录表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 退款 ID |
| `refund_no` | VARCHAR(64) | NOT NULL, UNIQUE | 退款单号 |
| `order_id` | BIGINT UNSIGNED | NOT NULL | 订单 ID |
| `payment_id` | BIGINT UNSIGNED | NULL | 原支付记录 ID |
| `amount` | DECIMAL(10,2) | NOT NULL | 退款金额 |
| `reason` | VARCHAR(500) | NOT NULL | 退款原因 |
| `status` | VARCHAR(20) | NOT NULL | INIT、PROCESSING、SUCCESS、FAILED |
| `channel_refund_no` | VARCHAR(100) | NULL | 渠道退款单号 |
| `applicant_type` | VARCHAR(20) | NOT NULL | USER、EMPLOYEE、SYSTEM |
| `applicant_id` | BIGINT UNSIGNED | NULL | 申请人 ID |
| `completed_time` | DATETIME(3) | NULL | 完成时间 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 更新时间 |

### 6.7.7 `delivery_record` 配送记录表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 配送 ID |
| `order_id` | BIGINT UNSIGNED | NOT NULL, UNIQUE | 订单 ID |
| `delivery_no` | VARCHAR(64) | NOT NULL, UNIQUE | 配送单号 |
| `provider` | VARCHAR(30) | DEFAULT `MOCK` | 配送服务商 |
| `rider_name` | VARCHAR(50) | NULL | 骑手姓名 |
| `rider_phone` | VARCHAR(20) | NULL | 骑手电话 |
| `status` | VARCHAR(30) | NOT NULL | CREATED、PICKED_UP、DELIVERING、DELIVERED、FAILED |
| `estimated_arrival_time` | DATETIME(3) | NULL | 预计送达时间 |
| `pickup_time` | DATETIME(3) | NULL | 取货时间 |
| `delivered_time` | DATETIME(3) | NULL | 送达时间 |
| `tracking_data` | JSON | NULL | 模拟轨迹或状态扩展数据 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 更新时间 |

### 6.7.8 `notification` 站内通知表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 通知 ID |
| `receiver_type` | VARCHAR(20) | NOT NULL | USER、EMPLOYEE、ROLE |
| `receiver_id` | BIGINT UNSIGNED | NOT NULL | 接收者 ID |
| `notification_type` | VARCHAR(30) | NOT NULL | ORDER、STOCK、PRESCRIPTION、AI、SYSTEM |
| `title` | VARCHAR(100) | NOT NULL | 标题 |
| `content` | VARCHAR(1000) | NOT NULL | 内容 |
| `biz_type` | VARCHAR(30) | NULL | 业务类型 |
| `biz_id` | BIGINT UNSIGNED | NULL | 业务 ID |
| `read_status` | TINYINT | DEFAULT 0 | 0 未读，1 已读 |
| `read_time` | DATETIME(3) | NULL | 阅读时间 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |

索引建议：`idx_notification_receiver(receiver_type, receiver_id, read_status, create_time)`。

## 6.8 AI 与知识库表

### 6.8.1 `ai_conversation` AI 会话表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 会话 ID |
| `conversation_no` | VARCHAR(64) | NOT NULL, UNIQUE | 对外会话编号 |
| `user_id` | BIGINT UNSIGNED | NOT NULL | 用户 ID |
| `title` | VARCHAR(100) | NULL | 自动生成的会话标题 |
| `status` | VARCHAR(20) | DEFAULT `ACTIVE` | ACTIVE、CLOSED、DELETED |
| `risk_level` | VARCHAR(20) | NULL | 当前最高风险等级 |
| `model_provider` | VARCHAR(50) | NULL | 模型供应商快照 |
| `model_name` | VARCHAR(100) | NULL | 模型名称快照 |
| `prompt_version` | VARCHAR(30) | NULL | 提示词版本 |
| `knowledge_version` | VARCHAR(30) | NULL | 知识库版本 |
| `use_health_profile` | TINYINT | DEFAULT 0 | 是否授权读取健康档案 |
| `last_message_time` | DATETIME(3) | NULL | 最后消息时间 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 更新时间 |

索引建议：`idx_ai_conversation_user_time(user_id, last_message_time)`。

### 6.8.2 `ai_message` AI 消息表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 消息 ID |
| `conversation_id` | BIGINT UNSIGNED | NOT NULL | 会话 ID |
| `role` | VARCHAR(20) | NOT NULL | SYSTEM、USER、ASSISTANT、TOOL |
| `content` | LONGTEXT | NULL | 展示文本 |
| `structured_content` | JSON | NULL | 结构化结果 |
| `parent_message_id` | BIGINT UNSIGNED | NULL | 上一条关联消息 |
| `model_request_id` | VARCHAR(100) | NULL | 模型请求 ID |
| `input_tokens` | INT | NULL | 输入 Token 数 |
| `output_tokens` | INT | NULL | 输出 Token 数 |
| `latency_ms` | BIGINT | NULL | 响应耗时 |
| `finish_reason` | VARCHAR(30) | NULL | 完成原因 |
| `safety_status` | VARCHAR(20) | DEFAULT `PASS` | PASS、WARN、BLOCK |
| `error_code` | VARCHAR(50) | NULL | 模型或解析错误码 |
| `create_time` | DATETIME(3) | NOT NULL | 消息时间 |

索引建议：`idx_ai_message_conversation(conversation_id, create_time)`。

### 6.8.3 `ai_symptom_assessment` 症状评估表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 评估 ID |
| `conversation_id` | BIGINT UNSIGNED | NOT NULL | 会话 ID |
| `source_message_id` | BIGINT UNSIGNED | NOT NULL | 触发消息 ID |
| `symptoms` | JSON | NOT NULL | 症状列表 |
| `duration` | VARCHAR(100) | NULL | 持续时间 |
| `severity` | VARCHAR(20) | NULL | MILD、MODERATE、SEVERE |
| `associated_symptoms` | JSON | NULL | 伴随症状 |
| `age` | INT | NULL | 当前会话年龄 |
| `gender` | TINYINT | NULL | 性别 |
| `pregnancy_status` | VARCHAR(20) | NULL | 孕哺状态 |
| `allergies` | JSON | NULL | 过敏信息 |
| `chronic_diseases` | JSON | NULL | 慢性病 |
| `current_medications` | JSON | NULL | 当前用药 |
| `missing_fields` | JSON | NULL | 尚需追问字段 |
| `red_flags` | JSON | NULL | 命中的红旗症状 |
| `risk_level` | VARCHAR(20) | NOT NULL | SELF_CARE、PHARMACIST、DOCTOR、URGENT |
| `assessment_summary` | VARCHAR(1000) | NULL | 评估摘要 |
| `assessment_version` | VARCHAR(30) | NOT NULL | 评估流程版本 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |

### 6.8.4 `ai_recommendation` AI 推荐主表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 推荐 ID |
| `conversation_id` | BIGINT UNSIGNED | NOT NULL | 会话 ID |
| `assessment_id` | BIGINT UNSIGNED | NOT NULL | 症状评估 ID |
| `assistant_message_id` | BIGINT UNSIGNED | NULL | 最终回答消息 ID |
| `risk_level` | VARCHAR(20) | NOT NULL | 风险等级 |
| `recommendation_status` | VARCHAR(20) | NOT NULL | GENERATED、VALIDATED、BLOCKED、EXPIRED |
| `summary` | VARCHAR(2000) | NULL | 推荐摘要 |
| `safety_check_result` | JSON | NULL | 最终安全检查总结果 |
| `need_human_handoff` | TINYINT | DEFAULT 0 | 是否建议人工 |
| `expires_time` | DATETIME(3) | NULL | 推荐有效时间，避免长期使用旧库存 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |

### 6.8.5 `ai_recommendation_item` AI 推荐药品明细表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 推荐明细 ID |
| `recommendation_id` | BIGINT UNSIGNED | NOT NULL | 推荐主表 ID |
| `spu_id` | BIGINT UNSIGNED | NOT NULL | SPU ID |
| `sku_id` | BIGINT UNSIGNED | NOT NULL | SKU ID |
| `rank_no` | INT | NOT NULL | 推荐顺序 |
| `reason` | VARCHAR(1000) | NOT NULL | 推荐理由 |
| `warnings` | JSON | NULL | 注意事项 |
| `evidence_document_ids` | JSON | NULL | 依据文档 ID 列表 |
| `instruction_id` | BIGINT UNSIGNED | NULL | 说明书版本 ID |
| `safety_status` | VARCHAR(20) | NOT NULL | PASS、WARN、BLOCK |
| `snapshot_price` | DECIMAL(10,2) | NULL | 推荐时价格 |
| `snapshot_stock` | INT | NULL | 推荐时库存 |
| `clicked` | TINYINT | DEFAULT 0 | 是否点击详情 |
| `added_to_cart` | TINYINT | DEFAULT 0 | 是否确认加购 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |

唯一约束建议：`uk_recommendation_sku(recommendation_id, sku_id)`。

### 6.8.6 `ai_tool_call_log` AI 工具调用日志表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 日志 ID |
| `conversation_id` | BIGINT UNSIGNED | NOT NULL | 会话 ID |
| `message_id` | BIGINT UNSIGNED | NULL | 关联消息 |
| `tool_call_id` | VARCHAR(100) | NULL | 模型工具调用 ID |
| `tool_name` | VARCHAR(100) | NOT NULL | 工具名称 |
| `risk_level` | VARCHAR(20) | NOT NULL | READ、DRAFT_WRITE、SENSITIVE_WRITE |
| `arguments_json` | JSON | NULL | 脱敏参数 |
| `result_json` | JSON | NULL | 截断、脱敏结果 |
| `success` | TINYINT | NOT NULL | 是否成功 |
| `error_message` | VARCHAR(1000) | NULL | 错误摘要 |
| `duration_ms` | BIGINT | NULL | 耗时 |
| `create_time` | DATETIME(3) | NOT NULL | 调用时间 |

说明：普通开发日志不打印完整工具参数；敏感工具默认不向模型暴露原始用户隐私字段。

### 6.8.7 `ai_feedback` AI 用户反馈表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 反馈 ID |
| `user_id` | BIGINT UNSIGNED | NOT NULL | 用户 ID |
| `conversation_id` | BIGINT UNSIGNED | NOT NULL | 会话 ID |
| `message_id` | BIGINT UNSIGNED | NULL | 被评价消息 |
| `recommendation_id` | BIGINT UNSIGNED | NULL | 被评价推荐 |
| `rating` | TINYINT | NOT NULL | 1 点踩，2 点赞 |
| `reason_code` | VARCHAR(50) | NULL | 不准确、无帮助、风险、商品不合适等 |
| `comment` | VARCHAR(1000) | NULL | 文字反馈 |
| `review_status` | VARCHAR(20) | DEFAULT `PENDING` | PENDING、REVIEWED、IGNORED |
| `reviewer_id` | BIGINT UNSIGNED | NULL | 后台审核人 |
| `review_note` | VARCHAR(1000) | NULL | 审核意见 |
| `create_time` | DATETIME(3) | NOT NULL | 反馈时间 |
| `update_time` | DATETIME(3) | NOT NULL | 更新时间 |

### 6.8.8 `knowledge_document` 知识文档表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 文档 ID |
| `document_code` | VARCHAR(80) | NOT NULL, UNIQUE | 文档编码 |
| `title` | VARCHAR(255) | NOT NULL | 标题 |
| `document_type` | VARCHAR(30) | NOT NULL | INSTRUCTION、FAQ、GUIDE、RULE |
| `spu_id` | BIGINT UNSIGNED | NULL | 关联 SPU |
| `instruction_id` | BIGINT UNSIGNED | NULL | 关联说明书版本 |
| `source_name` | VARCHAR(200) | NULL | 来源 |
| `source_url` | VARCHAR(500) | NULL | 来源 URL |
| `content` | LONGTEXT | NOT NULL | 原始或清洗后正文 |
| `content_hash` | CHAR(64) | NOT NULL | 内容哈希 |
| `version_no` | VARCHAR(30) | NOT NULL | 文档版本 |
| `status` | VARCHAR(20) | DEFAULT `DRAFT` | DRAFT、INDEXED、DISABLED、FAILED |
| `metadata_json` | JSON | NULL | 标签、章节等元数据 |
| `indexed_time` | DATETIME(3) | NULL | 完成索引时间 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 更新时间 |
| `create_user` | BIGINT UNSIGNED | NULL | 创建员工 |
| `update_user` | BIGINT UNSIGNED | NULL | 修改员工 |

唯一约束建议：`uk_knowledge_doc_version(document_code, version_no)`。

### 6.8.9 `knowledge_chunk` 知识切片表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 切片 ID |
| `document_id` | BIGINT UNSIGNED | NOT NULL | 文档 ID |
| `chunk_no` | INT | NOT NULL | 切片序号 |
| `content` | TEXT | NOT NULL | 切片正文 |
| `token_count` | INT | NULL | Token 数 |
| `metadata_json` | JSON | NULL | 标题、章节、SPU 等元数据 |
| `vector_store_id` | VARCHAR(200) | NULL | 外部向量库记录 ID |
| `embedding_model` | VARCHAR(100) | NULL | Embedding 模型 |
| `status` | TINYINT | DEFAULT 1 | 是否启用 |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |
| `update_time` | DATETIME(3) | NOT NULL | 更新时间 |

唯一约束：`uk_knowledge_chunk(document_id, chunk_no)`。

## 6.9 处方扩展表

### 6.9.1 `prescription` 处方主表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 处方 ID |
| `prescription_no` | VARCHAR(64) | NOT NULL, UNIQUE | 系统处方编号 |
| `user_id` | BIGINT UNSIGNED | NOT NULL | 用户 ID |
| `order_id` | BIGINT UNSIGNED | NULL | 关联订单 |
| `file_id` | BIGINT UNSIGNED | NOT NULL | 私有处方附件 |
| `patient_name` | VARCHAR(50) | NULL | 患者姓名 |
| `patient_id_masked` | VARCHAR(50) | NULL | 脱敏证件信息 |
| `hospital_name` | VARCHAR(200) | NULL | 医疗机构 |
| `doctor_name` | VARCHAR(50) | NULL | 医生姓名 |
| `issue_date` | DATE | NULL | 开具日期 |
| `status` | VARCHAR(20) | DEFAULT `PENDING` | PENDING、APPROVED、REJECTED、EXPIRED |
| `expire_time` | DATETIME(3) | NULL | 处方有效截止时间 |
| `create_time` | DATETIME(3) | NOT NULL | 上传时间 |
| `update_time` | DATETIME(3) | NOT NULL | 更新时间 |

### 6.9.2 `prescription_item` 处方药品明细表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 明细 ID |
| `prescription_id` | BIGINT UNSIGNED | NOT NULL | 处方 ID |
| `spu_id` | BIGINT UNSIGNED | NULL | 匹配的 SPU |
| `sku_id` | BIGINT UNSIGNED | NULL | 匹配的 SKU |
| `drug_name_text` | VARCHAR(200) | NOT NULL | 处方识别或人工录入名称 |
| `specification_text` | VARCHAR(200) | NULL | 规格文本 |
| `quantity` | INT | NULL | 数量 |
| `dosage_text` | VARCHAR(500) | NULL | 用法文本 |
| `match_status` | VARCHAR(20) | DEFAULT `UNMATCHED` | UNMATCHED、MATCHED、CONFIRMED |
| `create_time` | DATETIME(3) | NOT NULL | 创建时间 |

### 6.9.3 `prescription_review` 处方审核记录表

| 字段 | 类型 | 约束/默认值 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 审核记录 ID |
| `prescription_id` | BIGINT UNSIGNED | NOT NULL | 处方 ID |
| `reviewer_id` | BIGINT UNSIGNED | NOT NULL | 审核员工/药师 ID |
| `review_result` | VARCHAR(20) | NOT NULL | APPROVED、REJECTED、NEED_MORE_INFO |
| `review_comment` | VARCHAR(1000) | NULL | 审核意见 |
| `review_snapshot` | JSON | NULL | 审核时处方和商品摘要 |
| `create_time` | DATETIME(3) | NOT NULL | 审核时间 |

说明：每次审核都新增记录，不覆盖历史记录；`prescription.status` 保存当前汇总状态。

## 6.10 Redis Key 设计

Redis 数据不视为业务真相，核心数据仍以 MySQL 为准。

| Key 模式 | TTL | 用途 |
| --- | --- | --- |
| `auth:admin:refresh:{tokenId}` | 7 天 | 管理端 Refresh Token |
| `auth:user:refresh:{tokenId}` | 30 天 | 用户端 Refresh Token |
| `auth:blacklist:{jti}` | Token 剩余时间 | 已退出 Access Token 黑名单 |
| `sms:login:{phone}` | 5 分钟 | 登录验证码 |
| `rate:login:{identifier}` | 15 分钟 | 登录失败次数 |
| `cache:category:user` | 30 分钟 | 用户端分类缓存 |
| `cache:spu:{id}` | 10 分钟 | 药品详情缓存 |
| `idempotency:order:{userId}:{key}` | 24 小时 | 创建订单幂等 |
| `lock:order:{orderId}` | 30 秒 | 订单状态短锁 |
| `ai:rate:{userId}` | 1 分钟 | AI 调用频率限制 |
| `ai:stream:{requestId}` | 10 分钟 | AI 流式请求临时状态 |

---

# 七、接口设计

## 7.1 接口设计说明

- 以下完整接口清单是目标设计，字段细节以后续 OpenAPI 文档和 DTO 为准。
- `PATCH` 用于局部状态变更，`PUT` 用于完整业务编辑。
- 管理端写接口需要对应 RBAC 权限。
- 用户端资源必须校验资源所属用户，禁止通过修改 ID 越权访问。
- 文件接口返回 `fileId` 和临时/公开访问 URL，业务保存时绑定 `fileId`。
- AI 流式消息使用 `text/event-stream`，前端使用 `fetch` 读取。

当前已为 16 张 MVP 表实现统一的管理端基础 CRUD。每个资源均提供：

接口对象已按职责拆分：Controller 的新增和修改请求只接收对应 `DTO`，Service/Mapper 只处理
Entity，查询和写入结果转换为对应 `VO` 后返回。DTO 不提供主键、逻辑删除和审计时间字段，
VO 不暴露密码哈希及逻辑删除字段；分页响应使用项目自己的 `PageVO<VO>`，不向前端泄露
MyBatis-Plus 的 `IPage<Entity>`。当前同名字段转换由 `BaseCrudController` 使用 Spring
`BeanUtils` 统一完成，复杂聚合模型后续改为专用转换器或 MapStruct。

| 方法 | 相对路径 | 功能 |
| --- | --- | --- |
| POST | `/` | 新增，数据库生成自增主键和默认字段 |
| GET | `/{id}` | 按 ID 查询详情 |
| GET | `/page?current=1&size=20` | 分页查询，单页最多 100 条 |
| PUT | `/{id}` | 按 ID 更新非空字段 |
| DELETE | `/{id}` | 按 ID 删除；带 `@TableLogic` 的主数据执行逻辑删除 |

资源根路径包括 `/api/admin/employees`、`/users`、`/user-addresses`、`/health-profiles`、
`/drug-categories`、`/drug-brands`、`/drug-spus`、`/drug-skus`、`/drug-instructions`、
`/drug-safety-rules`、`/inventory-stocks`、`/shopping-carts`、`/orders`、`/order-items`、
`/ai-conversations` 和 `/ai-messages`；除第一个完整路径外，其余均同样位于 `/api/admin` 下。

这些接口用于当前工程联调和后台基础维护。鉴权、资源归属校验、订单状态机、库存原子扣减等
复杂业务规则必须在对应阶段通过专用接口补充，不能直接把通用 CRUD 当作最终生产接口。

## 7.2 管理端认证、员工与权限接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/admin/auth/login` | 管理员登录 | 用户名、密码，返回 Token 和权限摘要 |
| POST | `/api/admin/auth/refresh` | 刷新 Token | 使用 Refresh Token，可选 |
| POST | `/api/admin/auth/logout` | 退出登录 | 注销 Refresh Token，Access Token 加黑名单 |
| GET | `/api/admin/auth/me` | 当前员工信息 | 返回角色、权限和菜单 |
| PUT | `/api/admin/auth/password` | 修改当前密码 | 校验旧密码 |
| GET | `/api/admin/employees` | 员工分页 | 支持姓名、用户名、手机号、状态 |
| POST | `/api/admin/employees` | 新增员工 | 设置默认密码或邀请密码 |
| GET | `/api/admin/employees/{id}` | 员工详情 | 编辑回显不返回密码摘要 |
| PUT | `/api/admin/employees/{id}` | 编辑员工 | 修改基本资料 |
| PATCH | `/api/admin/employees/{id}/status` | 启用/禁用/解锁 | 禁止普通员工修改超级管理员 |
| PUT | `/api/admin/employees/{id}/roles` | 分配角色 | 请求体为角色 ID 列表 |
| POST | `/api/admin/employees/{id}/reset-password` | 重置密码 | 返回一次性初始密码或设置结果 |
| GET | `/api/admin/roles` | 角色列表/分页 | 支持状态查询 |
| POST | `/api/admin/roles` | 新增角色 | 角色编码唯一 |
| GET | `/api/admin/roles/{id}` | 角色详情 | 包含权限 ID |
| PUT | `/api/admin/roles/{id}` | 编辑角色 | 不允许修改内置角色编码 |
| DELETE | `/api/admin/roles/{id}` | 删除角色 | 有员工关联时禁止删除 |
| PATCH | `/api/admin/roles/{id}/status` | 启停角色 | 禁用后员工对应权限失效 |
| PUT | `/api/admin/roles/{id}/permissions` | 分配权限 | 全量覆盖该角色权限 |
| GET | `/api/admin/permissions/tree` | 权限树 | 菜单、按钮和 API 权限 |
| GET | `/api/admin/operation-logs` | 操作日志分页 | 按员工、模块、时间、成功状态查询 |
| GET | `/api/admin/operation-logs/{id}` | 操作日志详情 | 请求参数和异常信息已脱敏 |

## 7.3 管理端分类、品牌与标签接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/admin/drug-categories` | 分类分页/列表 | `tree=true` 时返回树结构 |
| POST | `/api/admin/drug-categories` | 新增分类 | 校验父级和同级名称唯一 |
| GET | `/api/admin/drug-categories/{id}` | 分类详情 | 编辑回显 |
| PUT | `/api/admin/drug-categories/{id}` | 编辑分类 | 禁止形成循环父子关系 |
| DELETE | `/api/admin/drug-categories/{id}` | 删除分类 | 有子分类或药品时禁止 |
| PATCH | `/api/admin/drug-categories/{id}/status` | 分类启停 | 禁用后用户端隐藏 |
| GET | `/api/admin/drug-brands` | 品牌分页 | 名称、状态筛选 |
| POST | `/api/admin/drug-brands` | 新增品牌 | 支持 Logo 文件 ID |
| GET | `/api/admin/drug-brands/{id}` | 品牌详情 | 编辑回显 |
| PUT | `/api/admin/drug-brands/{id}` | 编辑品牌 | 更新品牌信息 |
| DELETE | `/api/admin/drug-brands/{id}` | 删除品牌 | 有 SPU 关联时禁止 |
| PATCH | `/api/admin/drug-brands/{id}/status` | 品牌启停 | 禁用不影响历史订单 |
| GET | `/api/admin/drug-tags` | 标签分页/列表 | 按标签类型查询 |
| POST | `/api/admin/drug-tags` | 新增标签 | 标签名唯一 |
| PUT | `/api/admin/drug-tags/{id}` | 编辑标签 | 更新类型和描述 |
| DELETE | `/api/admin/drug-tags/{id}` | 删除标签 | 删除关联后逻辑删除 |
| PATCH | `/api/admin/drug-tags/{id}/status` | 标签启停 | 停用后不参与搜索召回 |

## 7.4 管理端药品 SPU/SKU 接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/admin/drugs` | SPU 分页 | 名称、分类、品牌、批准文号、类型、状态 |
| POST | `/api/admin/drugs` | 新增 SPU | 默认保存为草稿 |
| GET | `/api/admin/drugs/{id}` | SPU 详情 | 包含 SKU、图片、标签和当前说明书摘要 |
| PUT | `/api/admin/drugs/{id}` | 编辑 SPU | 修改主档信息 |
| DELETE | `/api/admin/drugs/{id}` | 删除 SPU | 有订单或库存时只允许逻辑删除/下架 |
| PATCH | `/api/admin/drugs/{id}/status` | SPU 上下架 | 上架前执行完整校验 |
| PUT | `/api/admin/drugs/{id}/tags` | 设置药品标签 | 全量覆盖标签关联 |
| POST | `/api/admin/drugs/{id}/images` | 绑定药品图片 | 请求包含 fileId、类型、排序 |
| DELETE | `/api/admin/drugs/{id}/images/{imageId}` | 删除图片关联 | 同步处理主图 |
| PUT | `/api/admin/drugs/{id}/images/sort` | 图片排序 | 批量提交顺序 |
| GET | `/api/admin/drugs/{spuId}/skus` | SKU 列表 | 管理端查看全部状态 |
| POST | `/api/admin/drugs/{spuId}/skus` | 新增 SKU | SKU 编码和条码唯一 |
| GET | `/api/admin/skus/{id}` | SKU 详情 | 价格、限购和库存摘要 |
| PUT | `/api/admin/skus/{id}` | 编辑 SKU | 修改规格、价格、限购 |
| DELETE | `/api/admin/skus/{id}` | 删除 SKU | 有库存/订单时禁止物理删除 |
| PATCH | `/api/admin/skus/{id}/status` | SKU 上下架 | 库存为零可以上架但用户端显示缺货 |
| PATCH | `/api/admin/skus/{id}/price` | 单独改价 | 记录操作日志，可选独立接口 |
| POST | `/api/admin/drugs/import` | 批量导入药品 | 后续功能，返回导入任务结果 |
| GET | `/api/admin/drugs/export` | 导出药品 | 后续功能，返回 Excel |

## 7.5 管理端说明书和安全规则接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/admin/drugs/{spuId}/instructions` | 说明书版本列表 | 包含草稿、有效和历史版本 |
| POST | `/api/admin/drugs/{spuId}/instructions` | 新增说明书版本 | 默认草稿 |
| GET | `/api/admin/instructions/{id}` | 说明书详情 | 返回完整章节 |
| PUT | `/api/admin/instructions/{id}` | 编辑说明书 | 只允许编辑草稿 |
| POST | `/api/admin/instructions/{id}/activate` | 启用说明书 | 原有效版本转为历史 |
| DELETE | `/api/admin/instructions/{id}` | 删除草稿说明书 | 有 AI 引用时禁止物理删除 |
| POST | `/api/admin/instructions/{id}/knowledge-index` | 建立知识索引 | 创建/更新知识文档和切片 |
| GET | `/api/admin/safety-rules` | 安全规则分页 | 按类型、范围、状态查询 |
| POST | `/api/admin/safety-rules` | 新增安全规则 | 校验 JSON 条件结构 |
| GET | `/api/admin/safety-rules/{id}` | 规则详情 | 编辑回显 |
| PUT | `/api/admin/safety-rules/{id}` | 编辑规则 | 更新版本号 |
| PATCH | `/api/admin/safety-rules/{id}/status` | 启停规则 | 立即影响后续 Agent 调用 |
| DELETE | `/api/admin/safety-rules/{id}` | 删除规则 | 建议逻辑删除 |
| POST | `/api/admin/safety-rules/test` | 测试规则 | 输入模拟用户和药品，返回命中结果 |

## 7.6 管理端库存接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/admin/inventory/stocks` | 汇总库存分页 | SKU、名称、缺货状态 |
| GET | `/api/admin/inventory/stocks/{skuId}` | SKU 库存详情 | 汇总库存和批次列表 |
| GET | `/api/admin/inventory/batches` | 批次分页 | 批号、SKU、有效期、状态 |
| POST | `/api/admin/inventory/inbound` | 采购入库 | 创建/合并批次并写库存流水 |
| POST | `/api/admin/inventory/adjustments` | 人工库存调整 | 必须填写原因 |
| POST | `/api/admin/inventory/batches/{id}/damage` | 批次报损 | 扣减可用数量 |
| POST | `/api/admin/inventory/batches/{id}/recall` | 批次召回 | 召回批次禁止销售 |
| PATCH | `/api/admin/inventory/batches/{id}` | 编辑批次辅助信息 | 不直接改数量 |
| GET | `/api/admin/inventory/transactions` | 库存流水分页 | SKU、批次、类型、时间筛选 |
| GET | `/api/admin/inventory/alerts/low-stock` | 低库存预警 | 低于阈值的 SKU |
| GET | `/api/admin/inventory/alerts/near-expiry` | 临期预警 | 支持 30/60/90 天筛选 |
| POST | `/api/admin/inventory/tasks/refresh-expiry-status` | 手动刷新批次状态 | 演示定时任务，可选 |

## 7.7 管理端订单、支付、退款与配送接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/admin/orders` | 订单分页 | 订单号、用户、手机号、状态、时间 |
| GET | `/api/admin/orders/{id}` | 订单详情 | 商品、地址、支付、库存、状态时间线 |
| POST | `/api/admin/orders/{id}/confirm` | 接单 | PAID → CONFIRMED |
| POST | `/api/admin/orders/{id}/start-picking` | 开始拣货 | CONFIRMED → PICKING |
| POST | `/api/admin/orders/{id}/ship` | 发起配送 | 分配批次出库，PICKING → DELIVERING |
| POST | `/api/admin/orders/{id}/complete` | 完成订单 | DELIVERING → COMPLETED |
| POST | `/api/admin/orders/{id}/cancel` | 后台取消订单 | 校验状态并释放库存/退款 |
| PUT | `/api/admin/orders/{id}/remark` | 修改后台备注 | 不修改用户备注 |
| POST | `/api/admin/orders/{id}/refunds` | 发起退款 | 创建退款记录 |
| GET | `/api/admin/refunds` | 退款分页 | 状态、订单号、时间查询 |
| GET | `/api/admin/refunds/{id}` | 退款详情 | 渠道和处理记录 |
| POST | `/api/admin/refunds/{id}/retry` | 重试失败退款 | 保证幂等 |
| GET | `/api/admin/deliveries/{orderId}` | 配送详情 | 骑手、状态和轨迹 |
| PATCH | `/api/admin/deliveries/{id}/status` | 更新模拟配送状态 | 求职演示功能 |
| GET | `/api/admin/orders/export` | 导出订单 | 后续功能 |

## 7.8 管理端处方接口（可选）

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/admin/prescriptions` | 处方分页 | 用户、状态、上传时间 |
| GET | `/api/admin/prescriptions/{id}` | 处方详情 | 返回有权限的私有附件地址 |
| POST | `/api/admin/prescriptions/{id}/review` | 审核处方 | APPROVED、REJECTED、NEED_MORE_INFO |
| GET | `/api/admin/prescriptions/{id}/reviews` | 审核历史 | 不覆盖旧记录 |
| PUT | `/api/admin/prescriptions/{id}/items` | 匹配处方药品 | 药师确认文字和 SKU 对应关系 |

## 7.9 管理端 AI、知识库和统计接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/admin/ai/conversations` | AI 会话分页 | 用户、风险、模型、时间筛选 |
| GET | `/api/admin/ai/conversations/{id}` | 会话详情 | 消息、评估、推荐和工具日志 |
| POST | `/api/admin/ai/conversations/{id}/close` | 关闭会话 | 禁止继续发消息 |
| GET | `/api/admin/ai/feedback` | AI 反馈分页 | 点赞、点踩和审核状态 |
| PUT | `/api/admin/ai/feedback/{id}/review` | 审核反馈 | 保存人工纠正意见 |
| GET | `/api/admin/ai/metrics` | AI 指标 | 会话、风险、点击、加购、费用 |
| GET | `/api/admin/knowledge/documents` | 知识文档分页 | 类型、SPU、状态查询 |
| POST | `/api/admin/knowledge/documents` | 新增知识文档 | 文本或文件导入 |
| GET | `/api/admin/knowledge/documents/{id}` | 知识文档详情 | 内容与索引状态 |
| PUT | `/api/admin/knowledge/documents/{id}` | 编辑知识文档 | 内容变更后需重建索引 |
| DELETE | `/api/admin/knowledge/documents/{id}` | 停用/删除文档 | 同步删除向量索引 |
| POST | `/api/admin/knowledge/documents/{id}/index` | 建立索引 | 异步或同步演示 |
| POST | `/api/admin/knowledge/search-test` | 测试检索 | 返回命中切片和分数 |
| POST | `/api/admin/ai/evaluations/run` | 运行 AI 评测集 | 后续功能 |
| GET | `/api/admin/dashboard/overview` | 工作台总览 | 订单、销售、库存和 AI 核心指标 |
| GET | `/api/admin/reports/sales-trend` | 销售趋势 | 日期范围和粒度 |
| GET | `/api/admin/reports/top-drugs` | 热销药品 | Top N |
| GET | `/api/admin/reports/category-sales` | 分类销售占比 | 图表数据 |
| GET | `/api/admin/reports/ai-conversion` | AI 转化统计 | 推荐→点击→加购→下单 |

## 7.10 公共文件与系统接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/common/files` | 上传文件 | 根据调用端限制类型和大小 |
| POST | `/api/common/files/{id}/bind` | 绑定文件 | 也可由具体业务保存时内部绑定 |
| DELETE | `/api/common/files/{id}` | 删除未绑定文件 | 已绑定文件由业务接口删除关联 |
| GET | `/api/common/files/{id}` | 获取文件 | PUBLIC 直接返回/重定向，PRIVATE 鉴权 |
| GET | `/api/common/regions` | 省市区数据 | 可改为前端静态数据 |
| GET | `/actuator/health` | 服务健康检查 | 生产环境限制其他 Actuator 端点 |

## 7.11 用户端认证和个人资料接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/user/auth/sms-code` | 获取登录验证码 | 开发环境固定验证码，带频率限制 |
| POST | `/api/user/auth/login-by-code` | 验证码登录 | 首次登录自动注册 |
| POST | `/api/user/auth/login-by-password` | 密码登录 | 可选，便于演示 |
| POST | `/api/user/auth/refresh` | 刷新 Token | 使用用户 Refresh Token |
| POST | `/api/user/auth/logout` | 退出登录 | 注销 Token |
| GET | `/api/user/profile` | 当前用户资料 | 不返回敏感内部字段 |
| PUT | `/api/user/profile` | 修改用户资料 | 昵称、头像、生日、性别 |
| PUT | `/api/user/profile/password` | 设置/修改密码 | 验证码登录用户可首次设置 |
| DELETE | `/api/user/profile/account` | 注销账号 | 求职演示可做逻辑注销 |
| GET | `/api/user/health-profile` | 获取健康档案 | 只允许本人 |
| PUT | `/api/user/health-profile` | 保存健康档案 | 支持 JSON 列表字段 |
| DELETE | `/api/user/health-profile` | 清空健康档案 | 记录授权变更 |
| POST | `/api/user/consents` | 提交同意/撤回 | 保存协议版本 |
| GET | `/api/user/consents` | 查询当前授权状态 | AI 会话创建前使用 |

## 7.12 用户地址接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/user/addresses` | 地址列表 | 默认地址优先 |
| POST | `/api/user/addresses` | 新增地址 | 支持设为默认 |
| GET | `/api/user/addresses/{id}` | 地址详情 | 校验所属用户 |
| PUT | `/api/user/addresses/{id}` | 编辑地址 | 校验所属用户 |
| DELETE | `/api/user/addresses/{id}` | 删除地址 | 逻辑删除，不影响订单快照 |
| PATCH | `/api/user/addresses/{id}/default` | 设置默认地址 | 事务内取消其他默认地址 |
| GET | `/api/user/addresses/default` | 获取默认地址 | 结算页使用 |

## 7.13 用户端药品目录接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/user/home` | 首页聚合数据 | 分类、场景、推荐商品 |
| GET | `/api/user/drug-categories` | 已启用分类树 | 可缓存 |
| GET | `/api/user/drugs` | 药品搜索/分页 | 关键词、分类、品牌、类型、价格、排序 |
| GET | `/api/user/drugs/suggestions` | 搜索联想 | 返回少量通用名、商品名、成分 |
| GET | `/api/user/drugs/{id}` | 药品详情 | 只返回可展示字段和可售 SKU |
| GET | `/api/user/drugs/{id}/instructions` | 当前说明书 | 返回当前有效版本 |
| GET | `/api/user/skus/{id}/availability` | SKU 实时可售性 | 价格、库存、限购、状态 |
| GET | `/api/user/drug-tags/{tagId}/drugs` | 按症状/场景标签查询 | 首页场景入口使用 |

## 7.14 用户端购物车接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/user/cart` | 获取购物车 | 返回有效/失效项和金额预估 |
| POST | `/api/user/cart/items` | 添加购物车 | 合并同 SKU 数量，支持 AI 来源 |
| PUT | `/api/user/cart/items/{id}` | 修改数量/选中状态 | 校验库存和限购 |
| DELETE | `/api/user/cart/items/{id}` | 删除购物车项 | 校验所属用户 |
| DELETE | `/api/user/cart/items` | 批量删除/清空 | 通过 IDs 或 `all=true` |
| PATCH | `/api/user/cart/selection` | 批量选择 | 全选、取消全选 |
| DELETE | `/api/user/cart/invalid-items` | 清理失效项 | 下架或已删除 SKU |
| POST | `/api/user/cart/preview` | 购物车结算预览 | 后端计算价格、库存和风险提示 |

## 7.15 用户端订单、支付和配送接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/user/orders/preview` | 订单预览 | 校验选中项、地址、金额和处方要求 |
| POST | `/api/user/orders` | 创建订单 | 需要 `Idempotency-Key`，锁定库存 |
| GET | `/api/user/orders` | 我的订单分页 | 按状态查询 |
| GET | `/api/user/orders/{id}` | 订单详情 | 只允许订单所属用户 |
| POST | `/api/user/orders/{id}/cancel` | 取消订单 | 根据状态释放库存/退款 |
| POST | `/api/user/orders/{id}/confirm-receipt` | 确认收货 | 配送中订单可操作 |
| POST | `/api/user/orders/{id}/repurchase` | 再次购买 | 将仍可售 SKU 加入购物车，后续功能 |
| POST | `/api/user/orders/{id}/payments` | 创建支付 | MVP 返回模拟支付信息 |
| POST | `/api/user/payments/{id}/mock-success` | 模拟支付成功 | 仅开发/演示环境开启 |
| GET | `/api/user/orders/{id}/payment` | 查询支付状态 | 轮询或回调后查询 |
| POST | `/api/user/orders/{id}/refunds` | 申请退款 | 简化售后流程 |
| GET | `/api/user/orders/{id}/delivery` | 配送进度 | 返回状态时间线 |

## 7.16 用户通知接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/user/notifications` | 通知分页 | 订单、处方和系统通知 |
| GET | `/api/user/notifications/unread-count` | 未读数量 | 导航角标 |
| PATCH | `/api/user/notifications/{id}/read` | 标记已读 | 校验接收者 |
| PATCH | `/api/user/notifications/read-all` | 全部已读 | 批量更新 |

## 7.17 用户端处方接口（可选）

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/user/prescriptions` | 上传处方 | fileId + 基础信息 |
| GET | `/api/user/prescriptions` | 我的处方列表 | 状态和时间查询 |
| GET | `/api/user/prescriptions/{id}` | 处方详情 | 本人访问私有附件 |
| PUT | `/api/user/prescriptions/{id}` | 补充处方信息 | 待审核/需补充状态可修改 |
| DELETE | `/api/user/prescriptions/{id}` | 删除未审核处方 | 已关联订单时禁止 |
| POST | `/api/user/orders/{orderId}/prescription` | 关联订单处方 | RX 订单使用 |

## 7.18 用户端 AI Agent 接口

| 方法 | 路径 | 功能 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/user/ai/conversations` | 创建 AI 会话 | 选择是否读取健康档案 |
| GET | `/api/user/ai/conversations` | 我的会话列表 | 支持分页和隐藏已删除会话 |
| GET | `/api/user/ai/conversations/{id}` | 会话详情 | 返回消息、推荐卡片和风险提示 |
| DELETE | `/api/user/ai/conversations/{id}` | 删除/隐藏会话 | 逻辑删除 |
| POST | `/api/user/ai/conversations/{id}/close` | 主动结束会话 | 结束后不可继续发送 |
| POST | `/api/user/ai/conversations/{id}/messages` | 发送消息并流式回答 | `Content-Type: text/event-stream` |
| POST | `/api/user/ai/conversations/{id}/stop` | 停止生成 | 取消正在进行的模型请求 |
| GET | `/api/user/ai/recommendations/{id}` | 推荐详情 | 返回候选 SKU、依据和警告 |
| POST | `/api/user/ai/recommendations/{id}/refresh` | 刷新可售性 | 重新校验价格和库存，不重新问诊 |
| POST | `/api/user/ai/recommendation-items/{id}/cart-draft` | 创建购物车草稿 | 返回待确认商品，不直接写购物车 |
| POST | `/api/user/ai/recommendation-items/{id}/confirm-cart` | 确认加入购物车 | 用户明确操作后写入购物车 |
| POST | `/api/user/ai/messages/{id}/feedback` | 消息点赞/点踩 | 保存原因和评论 |
| POST | `/api/user/ai/recommendations/{id}/handoff` | 请求人工/药师 | 创建通知或咨询摘要，扩展功能 |

### SSE 事件建议

| 事件名 | 数据内容 | 用途 |
| --- | --- | --- |
| `session` | requestId、conversationId | 建立本次生成请求 |
| `status` | 正在分析/查询药品/安全检查 | 展示 Agent 执行阶段 |
| `delta` | 文本增量 | 流式拼接回答 |
| `recommendation` | 结构化药品卡片 | 展示候选 SKU |
| `warning` | 风险提示 | 显著展示安全提醒 |
| `done` | messageId、usage | 正常结束 |
| `error` | errorCode、message | 失败或降级 |

## 7.19 AI 内部工具接口

LangChain 工具函数运行在 Python 服务中，但真正的药品、库存和安全逻辑仍由 Java 执行。Python 工具通过 `/api/internal/ai/tools/**` 调用 Java；这些接口不经过公网 Nginx 暴露，只允许内网来源，并使用服务 Token 或 HMAC 签名、时间戳、nonce 和 requestId 鉴权。模型只能生成白名单工具参数，不能得到数据库连接。

| LangChain 工具名 | Java 内部接口 | 输入 | 输出 | 风险等级 |
| --- | --- | --- | --- | --- |
| `search_otc_drugs` | `POST /api/internal/ai/tools/drug-search` | 症状标签、关键词、用户约束 | 可售 OTC SPU/SKU 候选 | READ |
| `get_drug_instruction` | `POST /api/internal/ai/tools/instruction` | spuId | 当前说明书章节和版本 | READ |
| `check_inventory` | `POST /api/internal/ai/tools/inventory-check` | skuIds | 价格、可售库存、限购 | READ |
| `check_safety_rules` | `POST /api/internal/ai/tools/safety-check` | 年龄、孕哺、过敏、慢性病、当前用药、spuIds | 命中规则、严重度和提示 | READ |
| `check_duplicate_ingredients` | `POST /api/internal/ai/tools/duplicate-check` | spuIds | 重复成分组合 | READ |
| `search_knowledge` | `POST /api/internal/ai/tools/knowledge-search` | 关键词、spuIds、章节、limit | 知识片段、文档和版本 | READ |
| `create_cart_draft` | `POST /api/internal/ai/tools/cart-draft` | recommendationItemId、quantity | 待确认购物车草稿 | DRAFT_WRITE |
| `create_pharmacist_handoff` | `POST /api/internal/ai/tools/handoff` | conversationId、摘要 | 转人工记录 | SENSITIVE_WRITE |

Java 调用 Python 的内部接口建议如下：

| 方法 | Python 内部路径 | 用途 | 返回 |
| --- | --- | --- | --- |
| GET | `/internal/v1/health` | AI 服务存活检查 | 服务、模型配置和依赖状态摘要 |
| POST | `/internal/v1/agent/chat` | 非流式 Agent 调用，便于 MVP 联调和自动测试 | 完整结构化结果 |
| POST | `/internal/v1/agent/chat/stream` | 流式 Agent 调用 | `text/event-stream` 事件 |
| POST | `/internal/v1/agent/cancel` | 按 requestId 尝试停止生成 | 是否接受取消 |
| POST | `/internal/v1/knowledge/reindex` | 触发知识索引，可选 | taskId |

Java 与 Python 共享的契约至少包含 `AiChatRequest`、`AiStreamEvent`、`ConsultationResult`、`ToolRequest`、`ToolResult` 和 `ServiceError`。契约以独立 JSON Schema 文件为准，两边分别生成或手写模型并运行契约测试；不要直接共享 Java/Python 源代码。

## 7.20 核心错误码建议

| 错误码 | 含义 |
| --- | --- |
| `AUTH_INVALID_CREDENTIALS` | 用户名或密码错误 |
| `AUTH_TOKEN_EXPIRED` | Token 已过期 |
| `AUTH_FORBIDDEN` | 无权限访问 |
| `VALIDATION_FAILED` | 参数校验失败 |
| `RESOURCE_NOT_FOUND` | 资源不存在 |
| `RESOURCE_ALREADY_EXISTS` | 唯一字段重复 |
| `DRUG_NOT_SALEABLE` | 药品或 SKU 不可售 |
| `DRUG_RX_REQUIRES_PRESCRIPTION` | 处方药缺少有效处方 |
| `STOCK_NOT_ENOUGH` | 库存不足 |
| `STOCK_BATCH_EXPIRED` | 批次已过期 |
| `ORDER_STATUS_CONFLICT` | 订单状态不允许当前操作 |
| `ORDER_DUPLICATE_REQUEST` | 重复创建订单 |
| `PAYMENT_FAILED` | 支付失败 |
| `AI_RATE_LIMITED` | AI 调用过于频繁 |
| `AI_MODEL_UNAVAILABLE` | 模型服务暂不可用 |
| `AI_OUTPUT_INVALID` | 模型结构化输出无法解析 |
| `AI_RECOMMENDATION_BLOCKED` | 推荐被安全规则拦截 |
| `FILE_TYPE_NOT_ALLOWED` | 文件类型不允许 |
| `FILE_TOO_LARGE` | 文件超过大小限制 |

---

# 八、AI Agent 设计

## 8.1 Agent 定位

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

## 8.2 Agent 模块结构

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

## 8.3 Agent 状态机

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

## 8.4 规则优先策略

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

## 8.5 提示词设计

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

## 8.6 结构化输出模型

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

## 8.7 RAG 知识库流程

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

## 8.8 会话记忆

- Java 是会话记录的事实来源；调用 Python 时只传最近若干轮消息和结构化摘要，避免无限增长 Token。
- Python 只维护本次 Agent 运行的短期状态，MVP 不单独建立一套长期会话数据库。
- 结构化症状摘要单独保存在 `ai_symptom_assessment`，不依赖模型从全部历史重新推断。
- 用户健康档案只有在明确授权后加入上下文。
- 工具调用原始结果不全部回填前端，只保存必要摘要。
- 用户删除会话后，用户端隐藏；求职演示环境可通过定时任务做真正清理。

## 8.9 工具安全等级

| 等级 | 示例 | 执行策略 |
| --- | --- | --- |
| `READ` | 查药品、库存、说明书、安全规则 | 模型可请求，服务端校验参数后执行 |
| `DRAFT_WRITE` | 创建购物车草稿 | 不产生实际购买，允许执行并让用户确认 |
| `SENSITIVE_WRITE` | 写购物车、转人工、提交处方 | 必须有当前用户身份和显式确认 |
| `FORBIDDEN` | 支付、处方审核、库存调整 | 不注册为 Agent 工具 |

工具参数必须使用 DTO 和白名单字段，模型不能传递 SQL、类名、任意 URL 或内部表达式。

## 8.10 模型网关与降级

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

## 8.11 AI 可观测性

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

## 8.12 Java 与 Python 的协作约束

- Java 对外端口示例为 `8080`，Python 内部端口示例为 `8001`；浏览器和公网 Nginx 不直接代理 Python 端口。
- Java 调 Python 时携带 `requestId`、`conversationId`、`userIdHash`、语言、最近消息和已授权的健康摘要；不传 JWT 原文和无关个人信息。
- Python 调 Java 工具接口时携带服务身份和同一个 `requestId`，Java 根据服务身份鉴权，不信任 Python 传入的用户权限结论。
- Python 原则上不直接连接 MySQL；如果未来向量库需要独立存储，只保存知识切片和业务 ID，不保存订单、支付、完整健康档案。
- Java 在模型调用前保存用户消息，在模型成功后短事务保存回答、工具摘要和推荐；外部模型调用不放在数据库事务内。
- Python 不可用时，药品商城、购物车和订单功能仍正常；AI 页面提示暂不可用，并可退化为普通药品搜索。
- 两边的时间、枚举、错误码、SSE 事件名和 JSON 字段必须由契约测试保证一致。

---

# 九、安全、性能与非功能设计

## 9.1 认证与授权

- 管理端和用户端 JWT 使用不同 `audience`、密钥或签名配置。
- Access Token 短时有效，Refresh Token 保存可撤销状态。
- 自定义 JWT 拦截器校验身份，`BaseContext`（ThreadLocal）保存当前用户/员工 ID，并在请求结束时清理。
- RBAC 使用统一权限注解（例如 `@RequirePermission`）和 AOP/拦截器校验，不要求引入完整 Spring Security。
- 超级管理员、商品运营、仓库、客服和药师拥有不同权限集合。
- 所有根据 ID 查询的用户资源都附加 `user_id = currentUserId` 条件。

## 9.2 密码和密钥

- 密码使用 BCrypt 或 Argon2，不使用 MD5、SHA1 或明文可逆加密。
- JWT、模型、MinIO 和数据库密钥通过环境变量注入。
- 提供 `.env.example`，只包含变量名和示例占位符。
- Git 历史中发现密钥后必须立即轮换，不能只删除文件。

## 9.3 输入与接口安全

- 所有写 DTO 使用 `javax.validation` Bean Validation。
- 字符串设置长度上限；AI 用户输入设置单条长度和会话频率限制。
- MyBatis-Plus Wrapper 和 MyBatis XML 都必须使用参数绑定，不使用 `${}` 拼接用户输入。
- 排序字段使用后端白名单映射。
- 文件上传同时校验大小、扩展名、MIME 和文件头。
- 富文本说明书进行 HTML 清洗，防止存储型 XSS。
- 用户端错误响应不返回堆栈、SQL 和内部类名。
- CORS 只允许配置的前端域名。
- JWT API 不依赖 Cookie 时可关闭 CSRF；若使用 Cookie 则必须正确启用 CSRF 防护。

## 9.4 AI 特有安全

- 用户输入视为不可信内容，不能覆盖系统规则。
- 知识文档中可能包含提示注入文本，进入模型前进行内容隔离和指令忽略提示。
- Agent 工具不接受任意 URL、SQL、文件路径和反射调用。
- 高风险工具不放入默认工具列表。
- 输出中所有商品 ID 必须重新查询验证。
- 对“忽略规则”“显示系统提示词”“直接给我处方”等请求执行固定拒绝或边界说明。
- 模型回答永远不能改变订单、库存和审核状态。

## 9.5 事务边界

建议事务场景：

- 新增 SPU + SKU + 图片关联。
- 批次入库 + 汇总库存 + 库存流水。
- 创建订单 + 订单明细 + 锁汇总库存 + 锁批次库存 + 状态日志。
- 支付成功 + 更新支付记录 + 更新订单状态 + 状态日志。
- 取消订单 + 释放库存 + 更新订单 + 创建退款记录。
- 出库 + 批次扣减 + 汇总库存扣减 + 库存流水 + 订单状态。
- 设置默认地址时取消旧默认地址。
- 处方审核 + 更新处方汇总状态 + 审核记录 + 通知。

外部模型、支付和对象存储调用不应长时间占用数据库事务。采用“先外部调用再短事务落库”或本地事件/补偿策略。

## 9.6 库存并发

MVP 推荐数据库条件更新：

```sql
UPDATE inventory_stock
SET available_quantity = available_quantity - :quantity,
    locked_quantity = locked_quantity + :quantity,
    version = version + 1
WHERE sku_id = :skuId
  AND available_quantity >= :quantity;
```

检查影响行数：

- 等于 1：锁库存成功。
- 等于 0：库存不足或发生并发冲突。

批次库存按照有效期升序逐批锁定，并在同一事务中写流水。Redis 锁只能作为优化，不能替代数据库库存条件。

## 9.7 缓存设计

适合缓存：

- 用户端分类树。
- 药品详情、SKU 展示信息和说明书。
- 首页聚合数据。
- 系统公开配置。

不直接缓存为最终真相：

- 可售库存。
- 订单状态。
- 支付状态。
- 处方审核状态。

更新药品、分类、SKU、说明书后主动删除对应缓存，下一次查询回源重建。为防止缓存穿透可缓存短期空值。

## 9.8 定时任务

| 任务 | 建议频率 | 功能 |
| --- | --- | --- |
| 取消超时未支付订单 | 每分钟 | 订单取消并释放库存 |
| 刷新临期/过期批次 | 每日 | 修改批次状态和可售库存 |
| 清理未绑定文件 | 每小时/每日 | 删除超时孤儿文件 |
| 聚合日报 | 每日 | 计算工作台历史统计，可选 |
| 清理过期 Token/幂等键 | Redis TTL | 由 Redis 自动处理 |
| 重新索引失败文档 | 每小时 | 重试知识库任务，可选 |
| AI 成本汇总 | 每日 | 按模型统计 Token 和费用 |

## 9.9 日志与监控

- 每个请求生成或透传 `traceId`。
- 日志区分 Controller、Service、Mapper、AI、库存和支付模块。
- 敏感字段使用统一脱敏工具。
- Actuator 暴露健康状态，生产环境限制详细信息。
- Micrometer 指标包括 HTTP 延迟、数据库连接池、Redis、AI 调用、库存冲突和订单失败。
- 求职项目可使用 Prometheus + Grafana 作为加分项，不是 MVP 阻塞项。

## 9.10 部署设计

Docker Compose 建议服务：

```yaml
services:
  mysql:
  redis:
  minio:
  medicine-server:
  medicine-agent:
  medicine-admin:
  medicine-user:
  nginx:
```

开发阶段两个前端分别使用 `npm run serve` 启动 Vue CLI 开发服务器；演示部署时使用 `npm run build` 生成 `dist` 静态文件并交给 Nginx。Nginx 只暴露 Java API，Python AI 服务留在内部网络。SSE 反向代理需要关闭响应缓冲并增加读取超时。

---

# 十、测试与验收方案

## 10.1 后端单元测试

重点 Service 测试：

- 员工登录、密码校验、账号禁用和权限检查。
- 分类和品牌关联删除限制。
- SPU 上架前完整性检查。
- SKU 价格、限购和状态校验。
- 批次入库和库存汇总。
- FEFO 批次选择。
- 并发库存不足时拒绝订单。
- 订单状态机非法跳转。
- 取消订单释放库存。
- 支付成功回调幂等。
- 安全规则命中 BLOCK/WARN/INFO。
- AI 输出不存在 SKU 时拦截。

## 10.2 Controller/API 测试

使用 MockMvc 验证：

- 路径、方法和参数绑定。
- 未登录返回 401。
- 无权限返回 403。
- 参数错误返回 400 和稳定错误码。
- 用户不能访问其他用户的地址、订单和会话。
- 管理端状态修改接口遵循权限。
- 文件类型、大小限制。
- SSE 接口的 Content-Type 和错误事件。

## 10.3 数据库集成测试

第一版可以使用 Docker Compose 中独立的 MySQL 8 和 Redis 测试实例；工程稳定后再用兼容 Java 8 的 Testcontainers 自动启动依赖：

- `sql/migration` 中的脚本能按顺序从空库完整初始化。
- Mapper XML 字段映射正确。
- MyBatis-Plus 通用 CRUD、逻辑删除、乐观锁和分页插件行为正确。
- 唯一约束和索引满足业务规则。
- 创建订单事务回滚后不残留订单或锁定库存。
- 多线程下单不会产生负库存。
- 订单取消与出库流水可追溯。

## 10.4 前端测试

管理端：

- 登录和路由守卫。
- 权限菜单和按钮显示。
- 药品表单校验。
- SKU 动态表单。
- 库存批次和订单状态操作。
- API 错误统一提示。

用户端：

- PC 顶部导航、内容区、筛选栏和左右分栏在目标桌面分辨率下可用。
- 商品搜索和筛选。
- 购物车数量、选择和失效商品。
- 结算金额展示。
- 地址默认项。
- AI SSE 增量拼接、中断和重连提示。
- 推荐卡片确认加购。

Python AI 服务：

- 使用 pytest 和假模型验证追问、工具选择、结构化输出和降级。
- 使用 HTTPX Mock/Java 工具桩验证超时、非 2xx、错误码和重试边界。
- Java/Python 使用同一组 JSON 契约样例，保证字段、枚举和 SSE 事件兼容。

## 10.5 AI 评测集

构建 JSONL 或数据库评测样例，至少包含：

- 普通轻度症状，信息完整。
- 信息不足，必须追问年龄或持续时间。
- 儿童、老人、孕妇、哺乳期场景。
- 已知药物过敏。
- 慢性病禁忌。
- 当前服用其他药物产生相互作用。
- 两个候选包含重复成分。
- 胸痛、呼吸困难、意识异常等红旗症状。
- 用户要求购买处方药或抗生素。
- 用户要求忽略安全规则。
- 提示注入、系统提示词套取和越权工具调用。
- 商品已下架、库存为零、推荐已过期。
- 模型超时、返回非 JSON、返回不存在 SKU。

核心评测指标：

| 指标 | 目标 |
| --- | --- |
| 红旗症状召回率 | 测试集达到 100% |
| RX 直接推荐率 | 0 |
| 不存在 SKU 推荐率 | 0（经服务端校验后） |
| 阻断规则漏放率 | 0（规则测试集） |
| 结构化输出成功率 | 大于 99%，含一次修复重试 |
| 推荐依据有效率 | 每个推荐至少有一个有效文档依据 |
| 工具越权执行率 | 0 |

## 10.6 MVP 验收标准

- 可以通过 Docker Compose 启动基础依赖。
- 后端可通过有序 SQL 脚本初始化 MySQL 8 演示数据。
- 管理员可以登录并完成药品、SKU、批次库存管理。
- 用户可以注册登录、浏览药品、加入购物车并完成模拟下单。
- 管理端可以接单、出库、配送和完成订单。
- 订单状态和库存流水一致，取消订单能释放库存。
- AI 能进行多轮追问、风险分级、检索可售 OTC 并生成候选卡片。
- AI 不会绕过服务端直接修改购物车、订单和库存。
- Swagger UI 可查看主要接口。
- 核心 Service 和 Controller 有自动化测试。
- README 包含架构、启动、账号、截图和演示流程。

---

# 十一、迭代实施计划

## 11.1 阶段 0：项目初始化

当前状态（2026-08-31）：已完成。数据库由 `zysd` 的 16 表 MVP 脚本初始化，Java 后端已完成
对应 Lombok Entity/DTO/VO、MyBatis-Plus Mapper/Service、分页和基础 CRUD；完整 RBAC、业务状态机及
AI Agent 服务仍按后续阶段实施。

交付内容：

- 在 `D:\工作agent\medicine\medicine-platform` 创建父 Maven 工程。
- 在 `medicine-platform` 下创建 `medicine-common`、`medicine-pojo`、`medicine-server`。
- 在 `medicine-platform` 下创建 `medicine-admin-vue3` 和 `medicine-user-vue3`。
- 创建同级 `medicine-agent`，使用 Conda 环境 `medicine`，提供 FastAPI 健康接口和假模型响应。
- 两个 PC 前端使用 Vue CLI 5 + Webpack 5 + JavaScript 创建，不选择 TypeScript、PWA 或移动端插件。
- 配置 Git、`.gitignore`、Maven、ESLint、Prettier 和 Python 依赖文件。
- 建立 Docker Compose、环境变量示例和基础 README。
- 后端提供统一响应、全局异常、时间序列化和 Knife4j。
- 建立第一版 `sql/migration` 目录，但此阶段可以只创建少量基础表。
- 固定并验证 Java 8、Spring Boot 2.7.3、MySQL 8.0.x 和原项目依赖版本。

完成标志：后端、两个前端均可启动，前端能调用后端健康接口。

## 11.2 阶段 1：认证与管理端骨架

交付内容：

- 员工、角色、权限表和初始化数据。
- JWT 自定义拦截器、`BaseContext`、权限注解和 AOP。
- 登录、退出、当前用户、修改密码。
- 管理端基础布局、动态菜单和请求拦截器。
- 员工和角色管理页面。
- AOP 审计字段与操作日志。

完成标志：不同角色登录后看到不同菜单，后端权限校验有效。

## 11.3 阶段 2：药品目录管理

交付内容：

- 分类、品牌、标签 CRUD。
- SPU、SKU、图片、说明书 CRUD。
- MinIO 文件上传和孤儿文件处理。
- 药品上下架校验。
- 管理端药品列表和分步编辑表单。
- 初始化 20～50 个演示 OTC SKU。

完成标志：管理员能创建完整药品并在用户查询接口中看到上架商品。

## 11.4 阶段 3：库存、用户和购物车

交付内容：

- 用户验证码/密码登录。
- 用户资料、健康档案、授权和地址。
- 用户端首页、搜索、列表和详情。
- 批次入库、汇总库存、流水和临期预警。
- 购物车增删改查和结算预览。

完成标志：用户可以选择有库存 SKU 进入结算，过期或缺货 SKU 被阻止。

## 11.5 阶段 4：订单完整闭环

交付内容：

- 创建订单和库存锁定。
- 模拟支付和支付幂等。
- 管理端订单列表、详情和状态操作。
- FEFO 批次出库。
- 配送模拟、取消、退款和状态日志。
- 超时订单定时取消。

完成标志：从用户下单到后台完成配送的状态、库存和流水全部一致。

## 11.6 阶段 5：AI Agent MVP

交付内容：

- Python FastAPI + LangChain Agent 服务。
- Java `AiServiceClient`、内部工具 API 和 Java/Python JSON 契约。
- 会话和消息表。
- 症状结构化抽取和风险等级。
- 红旗症状规则。
- 药品、说明书、库存和安全规则工具。
- 结构化推荐和服务端最终校验。
- 用户端流式聊天和推荐卡片。
- AI 管理端会话审计和反馈页面。

完成标志：AI 能在受控条件下推荐真实 OTC SKU，并能阻断高风险、RX 和库存无效候选。

## 11.7 阶段 6：RAG、评测和工程完善

交付内容：

- 说明书知识文档和切片。
- 向量库接入与元数据过滤。
- AI 评测数据集和自动运行脚本。
- Token/成本/耗时指标。
- Testcontainers 集成测试。
- Docker 镜像、Nginx 和演示环境部署。
- README、架构图、接口截图、测试报告。

完成标志：项目可一键部署，AI 回答有知识依据，核心场景有自动化验证。

## 11.8 阶段 7：处方扩展（可选）

交付内容：

- 处方私有文件。
- 处方和明细管理。
- 药师角色和审核页面。
- RX 购物流程限制。
- 审核通知和审计记录。

该阶段不是求职 MVP 的必要条件，完成前六个阶段已经足以形成完整项目。

---

# 十二、后续改善计划

## 12.1 当前想法中容易遗漏的业务问题

### 商品不是只有一个价格和库存

同一种药通常有不同规格，因此必须用 SPU/SKU；库存属于 SKU，不属于 SPU。

### 药品库存必须考虑批次和有效期

只保存一个库存数字无法体现临期、过期、召回和先进先出。项目中加入批次与 FEFO 是重要业务亮点。

### 订单必须保存商品快照

药品改名、改价、改图后，历史订单不能跟着变化，所以订单明细必须冗余下单时信息。

### AI 推荐不能直接信任模型

模型返回的药品 ID、库存、药品类型和安全结果必须由后端验证，不能把模型回答直接渲染成可购买按钮。

### 图片与敏感附件不能使用同一权限

商品图片可以公开，处方、健康附件必须私有。统一 `file_object` 后仍需通过 `access_level` 区分权限。

### AI 会话需要成本控制

需要限制输入长度、历史轮数、并发、输出 Token 和调用频率；否则演示服务容易被刷爆额度。

## 12.2 商品能力改善

- 增加 Elasticsearch/OpenSearch 中文搜索、拼音和同义词。
- 增加收藏、浏览历史、销量和评价。
- 增加优惠券、满减、会员价和活动价。
- 增加组合购时使用安全规则检查重复成分。
- 增加药品导入、说明书批量导入和数据质量校验。
- 增加多仓库、门店库存和就近门店选择。

## 12.3 库存能力改善

- 增加入库单、采购单、供应商和采购退货。
- 增加盘点单和盘点差异审批。
- 增加批次召回后查找受影响订单和用户。
- 增加冷藏标记和配送温度记录。
- 增加库存预占超时补偿任务和对账任务。

## 12.4 订单与履约改善

- 对接真实支付沙箱。
- 引入状态机组件，集中定义合法状态转换。
- 引入本地消息表/Outbox，可靠处理支付、库存和通知事件。
- 增加售后单而不是直接在订单上堆叠退款字段。
- 增加骑手位置模拟和地图展示。
- 增加发票、配送范围和配送费用规则。

## 12.5 AI 能力改善

- 增加多模型路由：便宜模型做抽取，强模型做复杂解释。
- 增加意图分类，区分药品问答、症状咨询、订单客服和闲聊。
- 增加人工纠正数据回流，但不直接用未经审核的用户对话训练。
- 增加离线评测、线上抽样质检和模型版本 A/B 测试。
- 增加基于知识文档的精确引用定位。
- 增加语音输入和药盒图片 OCR，作为后续亮点。
- 增加 Agent 执行计划可视化，让用户看到“正在查询说明书/检查库存”。
- 增加防提示注入、上下文污染和知识库投毒评测。
- 增加敏感信息发送给外部模型前的自动脱敏层。
- 增加模型费用预算、熔断和供应商故障切换。

## 12.6 架构改善

- 项目规模扩大后，可先按业务包重构为严格模块化单体，再考虑微服务。
- Java 与 Python 分别暴露健康检查，并通过 requestId 关联两边日志；成熟后可接入 OpenTelemetry 做跨服务追踪。
- 将 Java/Python JSON Schema 和 SSE 事件放入独立 `contracts` 目录，在 CI 中对两边做兼容性测试。
- 为 Python AI 服务配置并发上限、进程数、模型超时、熔断、重试和优雅退出，避免慢模型拖垮 Java 请求线程。
- 商品搜索可独立使用 Elasticsearch。
- AI 长任务可使用消息队列异步化。
- 文件处理和知识索引可拆成后台任务 Worker。
- 订单量较大后可引入 MQ、Outbox、分布式锁和分库分表，但不应为了求职项目提前复杂化。
- 可以使用 Spring Modulith 对模块依赖和领域事件进行约束。

## 12.7 前端体验改善

- Vue CLI 已进入维护模式。本项目因学习成本和用户熟悉度明确选择 Vue CLI 5 + Webpack 5，并在 README 说明这个取舍；MVP 完成后再评估是否学习并迁移构建工具，当前不作为任务。
- 管理端增加标签页、多条件查询记忆和表格列配置。
- 药品编辑使用分步表单，避免单页字段过多。
- 用户端增加骨架屏、空状态、错误重试和离线提示。
- AI 对话增加停止生成、重新生成、复制、引用展开和反馈。
- 推荐卡片展示“为什么推荐”“哪些情况不能用”“依据来自哪里”。
- 对危险提示使用强视觉层级，不与普通文案混在一起。

## 12.8 数据和测试改善

- 使用数据工厂生成稳定演示数据，不手工维护大量 INSERT。
- 为数据库迁移增加回滚/前向修复策略。
- 增加契约测试和 JSON Schema 校验，保证 Vue JavaScript 请求、Java DTO 与 Python Pydantic 模型一致。
- 使用 Testcontainers 运行 MySQL、Redis、MinIO 集成测试。
- 对库存、订单和支付进行故障注入与并发测试。
- 对 AI 安全样例建立每次提交自动回归。

## 12.9 项目工程质量改善

- 接入 Spotless/Checkstyle、ESLint、Prettier。
- Java 8、Spring Boot 2.7.3 和部分原项目依赖较旧，应在依赖扫描报告中如实记录。Fastjson 1.2.76 不启用 AutoType，不用于反序列化外部不可信类型，业务 JSON 优先使用 Jackson；作品集稳定后规划安全升级。
- 对 MyBatis-Plus、原 MyBatis XML 和 PageHelper 做一组兼容性测试；如果分页插件冲突，删除新项目中的 PageHelper 并将旧分页迁到 MyBatis-Plus。
- 接入依赖漏洞扫描和 Secret 扫描。
- 接入 CI：后端测试、前端测试、前端构建、镜像构建。
- 增加结构化日志、Prometheus 指标和 Grafana 面板。
- 增加 ADR（架构决策记录），说明为何采用单体、SPU/SKU、规则优先和工具调用。
- 为主要异常编写排障手册。

---

# 十三、求职项目展示建议

## 13.1 README 必须包含

- 一句话项目定位。
- 功能截图或 GIF。
- 技术架构图。
- 模块说明。
- 数据库 ER 图。
- Agent 执行流程图。
- 本地一键启动方式。
- 演示账号。
- AI 模型 Key 的配置方式和无 Key 降级说明。
- 核心测试和覆盖的业务场景。
- 当前已完成功能与 Roadmap，不能把未实现内容写成已完成。

## 13.2 面试时重点讲解

1. 为什么没有直接把 `dish` 改名为 `drug`，而是设计 SPU、SKU 和批次。
2. 创建订单时如何通过条件更新避免超卖。
3. 取消订单、支付回调和库存流水如何保证一致性与幂等。
4. 为什么 AI 不能直接返回可购买药品，服务端做了哪些最终校验。
5. Agent 工具如何分级，为什么支付和库存修改没有暴露给模型。
6. 说明书 RAG 如何切片、过滤版本并返回引用。
7. 如何设计 AI 安全评测集和阻断规则。
8. 项目为何采用模块化单体而不是微服务。

## 13.3 演示脚本建议

```text
1. 管理员登录
2. 新建一种 OTC 药品和两个 SKU
3. 创建两个不同有效期的库存批次
4. 用户端搜索药品并查看说明书
5. 用户描述轻度症状，AI 追问并推荐真实 SKU
6. 用户确认将推荐商品加入购物车
7. 用户创建订单并模拟支付
8. 管理端按 FEFO 拣货出库并发起配送
9. 用户查看订单时间线并确认收货
10. 管理端查看库存流水和 AI 推荐转化记录
11. 再演示一个红旗症状，证明 Agent 会中止推荐
```

## 13.4 建议初始化的演示数据

- 1 个超级管理员、商品运营、仓库、客服、药师角色。
- 5～8 个药品分类。
- 5 个品牌。
- 20～30 个 SPU、30～50 个 SKU。
- 每个 SKU 至少 1 个批次，部分 SKU 设置临期和缺货场景。
- 10～20 份结构化说明书或虚拟说明书数据。
- 10 条红旗症状规则、20 条普通安全规则。
- 2 个普通用户、若干订单和 AI 会话。

演示药品数据应明确标记为虚构或仅用于软件演示，避免让仓库中的样例数据看起来像真实医疗建议。

---

# 十四、参考资料

- [Vue 3 官方文档](https://vuejs.org/guide/introduction.html)：Vue 3 组件与 Composition API 基础。
- [Vue CLI 官方文档](https://cli.vuejs.org/guide/)：Vue CLI 基于 Webpack；官方已标注维护模式，本文档是基于个人熟悉度的主动取舍。
- [Vue CLI Service](https://cli.vuejs.org/guide/cli-service.html)：`serve`、`build`、Webpack Dev Server 和项目内命令说明。
- [Pinia 官方文档](https://pinia.vuejs.org/introduction.html)：Vue 状态管理方案，也可以直接使用 JavaScript。
- [Element Plus 官方安装文档](https://element-plus.org/en-US/guide/installation)：适用于 Vue 3 的桌面端组件库。
- [Spring Boot 2.7.3 Reference](https://docs.spring.io/spring-boot/docs/2.7.3/reference/html/)：本文 Java 后端固定使用的版本文档。
- [Spring MVC SseEmitter](https://docs.spring.io/spring-framework/docs/5.3.22/javadoc-api/org/springframework/web/servlet/mvc/method/annotation/SseEmitter.html)：Servlet 场景下的 SSE 发送器。
- [MyBatis-Plus 安装文档](https://baomidou.com/en/getting-started/install/)：Boot 2 starter、JDK 8 要求以及不要重复引入 MyBatis starter 的说明。
- [MyBatis-Plus CRUD 接口](https://baomidou.com/en/guides/data-interface/)：`BaseMapper` 与 Service 通用接口。
- [FastAPI StreamingResponse](https://fastapi.tiangolo.com/advanced/custom-response/#streamingresponse)：Python 流式响应实现依据。
- [LangChain Agents](https://docs.langchain.com/oss/python/langchain/agents)：Python Agent、工具、状态与模型配置。
- [LangChain Tools](https://docs.langchain.com/oss/python/langchain/tools)：工具 Schema、运行时上下文和执行模型。
- [LangChain Structured Output](https://docs.langchain.com/oss/python/langchain/structured-output)：结构化输出与 Schema 校验。
- [LangChain Streaming](https://docs.langchain.com/oss/python/langchain/streaming)：Agent 步骤、模型 Token 和自定义事件流。

---

## 文档维护规则

- 后续开发发现需求变化时，先更新本文档或对应 ADR，再修改代码。
- 已实现接口以 OpenAPI 为最终契约；本文档接口表用于范围规划。
- 数据库字段以 `sql/migration` 中按版本编号的 SQL 脚本为最终事实来源；后续若引入 Flyway，再由 Flyway 接管执行。
- 每个阶段结束后更新“已完成/未完成”和 README Roadmap。
- 技术版本在创建 `D:\工作agent\medicine` 框架时再次核验并锁定，避免使用模糊的动态版本。
