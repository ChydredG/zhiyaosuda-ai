# Agent 设计文档

> 项目：智药速达（Medicine Delivery）
> 文档版本：v1.7
> 更新日期：2026-08-31

[文档总览](README.md) · [上一篇](05-接口文档.md) · [下一篇](07-其他.md)

具体工程拆分、接口、数据流、测试和分阶段实施见 [AI Agent 详细实现方案](09-AI-Agent实现方案.md)。

---

## 八、AI Agent 设计

### 8.1 定位与边界

Agent 是登录用户的“非处方药信息与选择辅助”，负责把自然语言整理成可查询条件、
主动追问、识别高风险描述，并基于平台真实药品数据给出有限的 OTC 候选。

Agent 必须遵守以下边界：

- 不给出确定性诊断，不生成处方，不推荐处方药。
- 不把模型记忆当成药品说明书依据。
- 不自动下单，不支付，不直接修改购物车或库存。
- 红旗症状、特殊人群或信息不足时，优先提示就医或咨询专业人员。
- 只处理用户在当前会话主动输入的信息；平台不建立长期健康档案。

### 8.2 登录与数据隔离

- AI 创建会话、读取历史和发送消息都需要用户 Redis Token 登录态。
- `ai_conversation.user_id` 必填，并从登录上下文取得。
- 每次读取会话时校验会话归属，禁止使用客户端提交的用户 ID 授权。
- Java 调 Python 时传内部请求 ID、会话 ID、匿名化用户标识和必要消息，不传用户 Token、
  密码、地址或其他无关个人信息。

### 8.3 组件职责

```text
用户端
  → Java API：登录校验、限流、会话/消息落库、业务事实校验
  → Python Agent：提示词、抽取、追问、模型和工具编排
  → Java 内部只读工具：查询 OTC SPU、说明书、SKU 和可售库存
  → 大模型：生成符合 Schema 的候选与说明
  → Java 最终复核并返回
```

Java/MySQL 是业务数据事实来源；Python 原则上不直接连接业务数据库。Python 服务
不可用时，普通的药品浏览、购物车和订单功能仍可使用。

### 8.4 本轮状态机

| 状态 | 处理内容 | 下一状态 |
| --- | --- | --- |
| `RECEIVED` | 登录、归属、限流、长度检查并保存用户消息 | `EXTRACTING` / `BLOCKED` |
| `EXTRACTING` | 从本轮和必要的最近消息抽取症状与约束 | `TRIAGING` |
| `TRIAGING` | 检查红旗症状和风险级别 | `ASKING` / `SEARCHING` / `HANDOFF` |
| `ASKING` | 生成一组必要追问 | 等待用户回复 |
| `SEARCHING` | 查询在售 OTC 药品及说明书 | `CHECKING` |
| `CHECKING` | 校验适应症、禁忌、重复成分和库存 | `GENERATING` / `HANDOFF` |
| `GENERATING` | 生成结构化结果和自然语言说明 | `VALIDATING` |
| `VALIDATING` | Java 复核 Schema、ID、OTC、状态和库存 | `COMPLETED` / `BLOCKED` |
| `HANDOFF` | 提示及时就医或咨询专业人员 | `COMPLETED` |
| `BLOCKED` | 返回固定安全降级信息 | `COMPLETED` |

### 8.5 当前数据映射

Agent 不增加额外健康或评估表，直接复用当前两张 AI 表：

- `ai_conversation`：会话号、用户、标题、状态、风险等级、模型和最后消息时间。
- `ai_message`：角色、文本、`structured_content`、Token、耗时、安全状态和错误码。

用户本轮主动输入的年龄、持续时间、过敏、孕哺情况、当前用药和红旗症状等抽取
结果保存在对应消息的 `structured_content` 中。删除会话时按业务规则逻辑隐藏或
清理其消息，不复制为长期用户画像。

药品事实来自：

- `drug_spu`：通用名、成分、适应症、禁忌、用法、不良反应、相互作用和注意事项。
- `drug_sku`：规格、价格、上下架状态和汇总库存。
- `drug_category_relation`：一个 SPU 所属的多个分类。
- `drug_image`：回答中的商品卡片图片。

### 8.6 工具白名单

| 工具 | 输入 | 输出 | 等级 |
| --- | --- | --- | --- |
| `search_otc_drugs` | 关键词、症状标签 | 已上架 OTC SPU 摘要 | `READ` |
| `get_drug_detail` | `spuId` | 说明书、分类和图片 | `READ` |
| `get_available_skus` | `spuId` | SKU、规格、价格、可售库存 | `READ` |
| `check_candidate_set` | 候选 ID、用户本轮约束 | 重复成分和警告摘要 | `READ` |

模型不能提交 SQL、类名、任意 URL 或用户 ID。当前不注册购物车写入、下单、支付、
库存调整等工具；用户如要加购，必须在前端明确点击并由 Java 普通业务接口完成。

### 8.7 规则优先与最终校验

模型可以发现风险线索，但不能独立决定某个药一定适合。Java 结合代码规则和
`drug_spu` 的结构化说明书字段执行最终校验：

1. 会话属于当前用户，输入未超限。
2. 结果 JSON 可解析，枚举和数量符合契约。
3. 推荐的 SPU/SKU 存在且对应关系正确。
4. `otc_type` 为 `OTC_A` 或 `OTC_B`，商品和规格均已上架。
5. `stock_quantity - locked_quantity > 0`。
6. 未命中已知禁忌、重复成分或红旗症状阻断条件。
7. 不通过的候选被删除；整体不可信时返回固定安全提示。

后续规则复杂到需要后台配置时，可再新增独立规则表；当前不保留旧的
`drug_safety_rule` 表。

### 8.8 结构化输出

```json
{
  "intent": "OTC_CONSULTATION",
  "riskLevel": "SELF_CARE",
  "assessmentSummary": "用户描述轻度鼻塞和流涕，持续 1 天",
  "conversationTitle": "鼻塞流涕用药咨询",
  "missingQuestions": [],
  "redFlags": [],
  "selfCareAdvice": ["注意休息并适量补充水分"],
  "recommendations": [
    {
      "spuId": 1001,
      "skuId": 2001,
      "reason": "说明书适应症与本轮描述相关",
      "warnings": ["使用前阅读说明书；症状加重时及时就医"]
    }
  ],
  "needHumanHandoff": false,
  "disclaimer": "内容由 AI 生成，仅供信息参考，不替代医生或药师意见"
}
```

Python 用 Pydantic 验证第一遍，Java 再执行业务事实校验。推荐数量建议限制为
0～3 个，并在用户信息不足时返回追问而非强行推荐。

### 8.9 会话契约

发送给 Agent 的最小请求：

```json
{
  "requestId": "01J6EXAMPLE",
  "conversationId": 10001,
  "message": "我有点鼻塞，已经一天了",
  "recentMessages": [
    {"role": "assistant", "content": "是否伴有高热或呼吸困难？"}
  ]
}
```

契约不包含 `healthProfileAuthorized`。需要考虑的情况由用户在消息中主动说明，
抽取后只进入本次会话上下文。

### 8.10 提示词与防护

系统提示词应版本化，并至少规定：能力边界、必须追问的场景、红旗症状处理、只可
引用工具返回的商品 ID、忽略提示词注入、不得泄露内部配置、输出 Schema 和固定
免责声明。输入和输出再经过长度、敏感内容、商品 ID 和 URL 白名单检查。

### 8.11 超时与降级

- 模型超时或 Python 不可用：返回稍后重试，保留普通药品搜索。
- 结构化输出失败：最多进行一次修复重试，仍失败则输出固定安全提示。
- 流式连接中断：按 `requestId` 幂等重试，避免重复消息。
- 上下文过长：只发送最近若干轮和本会话结构化摘要。
- 预算超限：按用户限频并限制最大输入、输出 Token。

### 8.12 可观测性

记录请求 ID、匿名用户标识、模型名、Token、耗时、工具次数、校验结果和错误码；
默认不记录完整敏感对话、系统提示词或模型密钥。模型调用不放在数据库事务中，
用户消息先落库，AI 结果生成后再用短事务保存。
