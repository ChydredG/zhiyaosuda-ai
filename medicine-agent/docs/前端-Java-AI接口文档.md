# 前端—Java AI 接口文档

## 1. 本阶段范围

微服务版同步与 SSE 共用同一条业务链路。

```text
Vue 用户端 -> Java 后端 -> Python Agent -> Java 最终校验与落库 -> Vue 用户端
```

用户端默认使用 SSE 发送消息，保留同步接口。两者的最终助手消息都在 Java 复核、事务提交后返回。主动取消和断线续传尚未实现。文中旧同步示例仅供识别字段，微服务版的公开行为以第 9 节为准。

## 2. 通用约定

- 浏览器请求前缀：`/api`
- 所有接口都必须登录，Header：`Authorization: Bearer {userToken}`
- 用户 ID 必须由 Java 从登录上下文取得，不能相信前端传入的用户 ID。
- 时间建议使用 ISO 8601，例如 `2026-09-03T14:30:00`。
- 会话状态建议为：`ACTIVE`、`CLOSED`、`DELETED`。
- 消息角色建议为：`USER`、`ASSISTANT`；内部 `SYSTEM`、`TOOL` 消息不返回用户端。

Java 统一响应：

```json
{
  "code": 1,
  "errorCode": null,
  "message": "success",
  "data": {}
}
```

失败示例：

```json
{
  "code": 0,
  "errorCode": "AI_AGENT_UNAVAILABLE",
  "message": "AI 服务暂时不可用，请稍后重试",
  "data": null
}
```

## 3. 前端已调用的接口

### 3.1 创建会话

`POST /api/user/agent/conversations`

请求体可为空：

```json
{}
```

也可以指定标题：

```json
{
  "title": "感冒用药咨询"
}
```

`title` 建议限制为 50 个字符。前端当前首次发送消息时自动创建会话，不主动填写标题。

成功响应 `data`：

```json
{
  "id": 101,
  "conversationNo": "AIC202609030001",
  "title": "新对话",
  "status": "ACTIVE",
  "riskLevel": "LOW",
  "modelName": null,
  "lastMessageTime": null,
  "createTime": "2026-09-03T14:30:00",
  "updateTime": "2026-09-03T14:30:00"
}
```

### 3.2 查询会话列表

`GET /api/user/agent/conversations?current=1&size=20`

成功响应 `data`：

```json
{
  "records": [
    {
      "id": 101,
      "conversationNo": "AIC202609030001",
      "title": "感冒用药咨询",
      "status": "ACTIVE",
      "riskLevel": "LOW",
      "modelName": "demo-provider",
      "lastMessageTime": "2026-09-03T14:32:00",
      "createTime": "2026-09-03T14:30:00",
      "updateTime": "2026-09-03T14:32:00"
    }
  ],
  "total": 1,
  "current": 1,
  "size": 20,
  "pages": 1
}
```

只返回当前登录用户未删除的会话，默认按 `lastMessageTime`、`id` 倒序。

### 3.3 查询会话详情

`GET /api/user/agent/conversations/{conversationId}`

响应结构与“创建会话”相同。Java 必须校验该会话属于当前用户。

### 3.4 查询历史消息

`GET /api/user/agent/conversations/{conversationId}/messages?size=50&beforeId=200`

- `size`：默认 20，最大 100。
- `beforeId`：可选，读取该消息 ID 之前的数据；前端首屏目前只传 `size=50`。
- `records` 必须按创建时间正序返回，便于前端直接从上到下展示。

成功响应 `data`：

```json
{
  "records": [
    {
      "id": 201,
      "role": "USER",
      "content": "成人感冒流鼻涕，有什么非处方药？",
      "structuredContent": null,
      "safetyStatus": "PASS",
      "errorCode": null,
      "createTime": "2026-09-03T14:31:00"
    },
    {
      "id": 202,
      "role": "ASSISTANT",
      "content": "请先确认是否发热，以及是否正在服用其他感冒药。",
      "structuredContent": {
        "intent": "OTC_RECOMMENDATION",
        "riskLevel": "LOW",
        "conversationTitle": "感冒流涕用药咨询",
        "missingQuestions": ["是否发热？", "是否正在服用其他感冒药？"],
        "recommendations": [],
        "needHumanHandoff": false,
        "disclaimer": "建议仅供参考，请按说明书使用。",
        "promptVersion": "v1"
      },
      "safetyStatus": "PASS",
      "errorCode": null,
      "createTime": "2026-09-03T14:31:05"
    }
  ],
  "hasMore": false,
  "nextBeforeId": null
}
```

`structuredContent` 推荐保存为 JSON 字段；不要把 Java 对象的 `toString()` 结果存入数据库。

### 3.5 发送消息并获取完整回答

`POST /api/user/agent/conversations/{conversationId}/messages`

请求体：

```json
{
  "requestId": "6aa096ed-cece-483e-a211-85f7fa184e6e",
  "message": "成人感冒流鼻涕，有什么非处方药？"
}
```

字段约束：

| 字段 | 必填 | 约束 | 用途 |
| --- | --- | --- | --- |
| `requestId` | 是 | 最长 64，单个用户内唯一 | 幂等、防止重复落库 |
| `message` | 是 | 去除首尾空格后 1～2000 字符 | 用户问题 |

成功响应 `data`：

```json
{
  "requestId": "6aa096ed-cece-483e-a211-85f7fa184e6e",
  "conversationId": 101,
  "conversationTitle": "感冒流涕用药咨询",
  "assistantMessage": {
    "id": 202,
    "role": "ASSISTANT",
    "content": "根据你描述的信息，可以先查看以下平台在售 OTC 药品。若症状加重或持续不缓解，请及时就医。",
    "structuredContent": {
      "intent": "OTC_RECOMMENDATION",
      "riskLevel": "LOW",
      "answer": "根据你描述的信息，可以先查看以下平台在售 OTC 药品。若症状加重或持续不缓解，请及时就医。",
      "conversationTitle": "感冒流涕用药咨询",
      "missingQuestions": [],
      "recommendations": [
        {
          "spuId": 12,
          "skuId": 35,
          "reason": "适用于缓解普通感冒相关症状",
          "warnings": ["请勿与含相同成分的感冒药重复使用"]
        }
      ],
      "needHumanHandoff": false,
      "disclaimer": "AI 建议仅供参考，不能替代医生或药师。",
      "promptVersion": "v1"
    },
    "safetyStatus": "PASS",
    "errorCode": null,
    "createTime": "2026-09-03T14:31:05"
  }
}
```

前端依赖以下字段，请不要随意改名：

- `data.assistantMessage.content`
- `data.assistantMessage.structuredContent.recommendations`
- `recommendations[].spuId`：点击候选药品后跳转药品详情。
- `recommendations[].skuId`、`reason`：用于后续展示规格和推荐理由。

推荐的 Java 处理顺序：

1. 从登录上下文取得用户 ID。
2. 校验会话存在、属于当前用户且状态为 `ACTIVE`。
3. 根据 `userId + requestId` 做幂等判断，并对会话加短期 Redis 锁。
4. 保存 `USER` 消息。
5. 查询最近 20 条用户与助手消息，组装 Python 请求。
6. 调用 Python Agent；模型网络调用不要放在数据库事务中。
7. 校验 Agent 返回的 SPU/SKU 是否真实存在、为 OTC、已上架且可售；剔除无效候选。
8. 保存 `ASSISTANT` 消息，并更新会话风险等级和最后消息时间。
9. 返回上面的 `AiChatResponseVO`，释放锁。

同一个 `requestId` 重试时，应直接返回第一次已经生成的结果，不能再次插入两条消息。

### 3.6 关闭会话

`PUT /api/user/agent/conversations/{conversationId}/close`

请求体为空。成功响应 `data` 可以返回更新后的会话，也可以返回 `null`。关闭后不允许再发送消息。

### 3.7 删除会话

`DELETE /api/user/agent/conversations/{conversationId}`

建议逻辑删除。成功响应 `data` 为 `null`。只能删除当前用户自己的会话。

## 4. Java 调用 Python Agent

Python 内部接口：

`POST http://127.0.0.1:8090/internal/agent/runs`

Header：

```http
Content-Type: application/json
X-Internal-Token: {内部服务密钥}
```

请求体：

```json
{
  "requestId": "6aa096ed-cece-483e-a211-85f7fa184e6e",
  "conversationId": 101,
  "message": "成人感冒流鼻涕，有什么非处方药？",
  "recentMessages": [
    {
      "role": "USER",
      "content": "成人，没有慢性病"
    },
    {
      "role": "ASSISTANT",
      "content": "请描述主要症状"
    }
  ]
}
```

Python 直接返回，不套 Java 的 `Result<T>`：

```json
{
  "requestId": "6aa096ed-cece-483e-a211-85f7fa184e6e",
  "conversationId": 101,
  "mode": "demo",
  "result": {
    "intent": "OTC_RECOMMENDATION",
    "riskLevel": "LOW",
    "answer": "请先确认是否发热，以及是否正在服用其他感冒药。",
    "conversationTitle": "感冒流涕用药咨询",
    "missingQuestions": ["是否发热？"],
    "recommendations": [],
    "needHumanHandoff": false,
    "disclaimer": "AI 建议仅供参考，不能替代医生或药师。",
    "promptVersion": "v1"
  }
}
```

Java 映射规则：

- `assistantMessage.content = result.answer`
- `assistantMessage.structuredContent = result`
- 首轮成功时，`ai_conversation.title = result.conversationTitle`
- `assistantMessage.safetyStatus` 根据 Java 最终安全校验结果填写。

## 5. 建议的 Java 类

```text
controller/user/UserAiController
dto/ai/AiConversationCreateDTO
dto/ai/AiMessageSendDTO
vo/ai/AiConversationVO
vo/ai/AiMessageVO
vo/ai/AiMessagePageVO
vo/ai/AiChatResponseVO
client/agent/AgentRunRequest
client/agent/AgentRunResponse
client/agent/AgentClient
service/UserAiService
service/impl/UserAiServiceImpl
```

DTO 只接收前端允许填写的字段；Entity 不直接作为 Controller 参数或响应。

## 6. 建议错误码

| HTTP 状态 | `errorCode` | 场景 |
| --- | --- | --- |
| 400 | `AI_MESSAGE_INVALID` | 消息为空、过长或参数格式错误 |
| 401 | `USER_NOT_LOGGED_IN` | Token 缺失或失效 |
| 403 | `AI_CONVERSATION_FORBIDDEN` | 会话不属于当前用户 |
| 404 | `AI_CONVERSATION_NOT_FOUND` | 会话不存在或已删除 |
| 409 | `AI_CONVERSATION_CLOSED` | 向已关闭会话发送消息 |
| 409 | `AI_CONVERSATION_BUSY` | 同一会话已有请求在运行 |
| 429 | `AI_RATE_LIMITED` | 用户请求过于频繁 |
| 502 | `AI_AGENT_UNAVAILABLE` | Python Agent 无法连接或返回异常 |
| 504 | `AI_MODEL_TIMEOUT` | Agent/模型调用超时 |
| 500 | `AI_OUTPUT_INVALID` | Agent 输出无法通过结构或业务校验 |

错误消息应适合直接展示给用户，不返回异常堆栈、模型密钥、内部提示词或数据库信息。

## 7. 安全与数据规则

- 每个带 `conversationId` 的接口都同时校验 `id + currentUserId`，防止越权读取。
- Agent 给出的药品 ID 只能作为候选；Java 必须按数据库重新查询并复核。
- 首版只允许推荐平台在售非处方药，不推荐处方药，不进行诊断。
- 命中严重症状、特殊人群或高风险条件时，应不给药品候选，并提示就医或咨询药师。
- 日志中不要完整记录 Token、内部密钥和用户敏感描述。
- `requestId` 幂等记录的有效期建议至少 24 小时。
- 同一会话建议同时只处理一条消息，避免上下文和消息顺序错乱。

## 8. 前后端联调验收

1. 未登录打开 AI 助手时跳转登录。
2. 首次发送自动创建会话，并在数据库生成用户消息和助手消息。
3. 刷新页面后能通过本地保存的会话 ID 恢复最近 50 条消息。
4. 重复提交相同 `requestId` 不产生重复消息。
5. 用户不能读取、关闭、删除或发送消息到其他用户的会话。
6. Python 服务不可用时，前端显示 Java 返回的可读错误提示。
7. 返回药品候选时，点击卡片可以进入正确的 SPU 详情页。
8. 关闭的会话不能继续发送；删除后前端下次发送会创建新会话。

## 9. 微服务版 P0 接口

用户端通过 `POST /api/user/agent/conversations/{conversationId}/messages/stream` 发送 `requestId` 与 `message`。成功时接收 `start → phase* → result → done`。失败时收到 `error`，根据 `retryable` 决定是否显示重试。阶段码仅支持 `ANALYZING` 与 `VERIFYING`。禁止展示增量草稿。重试必须保留用户、会话、requestId 和消息内容。

内部 `/internal/agent/runs` 与 `/internal/agent/runs/stream` 共用 `AgentRunResponse`。新增的顶层 decision 由 Python 服务端产生，取值为 ALLOW、ASK、HANDOFF、NO_MATCH、UNAVAILABLE、INFO 或 MOCK。模型仅生成内部草稿 AgentReply。ALLOW 要求本轮工具已核实对应 SPU 和 SKU，Java 还要调用目录服务复核。Java 不复用草稿的自由文本。新旧版本需同步发布。

Java 公开的 `assistantMessage.safetyStatus` 中只有 VERIFIED 可以展示精确商品卡。其他状态包括 BLOCKED、ASK、NO_MATCH、UNAVAILABLE、INFO、MOCK、LEGACY。BLOCKED 只提供咨询提示，未接通人工坐席。原 PASS 助手消息保留在数据库，读取时显示旧版提示，不再次发出原始内容。

本阶段拦截词来源于项目原有场景，仅覆盖近期用户消息中明确匹配的表达。否定、转述和跨对象咨询可能触发误拦截，也可能漏掉词表外的表达。此机制不能替代专业审核。
