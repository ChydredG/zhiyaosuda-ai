# 微服务 MyBatis-Plus 持久化改造说明

> 项目：智药速达（Medicine Delivery）  
> 文档版本：v1.0  
> 更新日期：2026-10-22

## 1. 改造目标

`medicine-cloud` 初版为了先验证服务边界、接口调用和分库结构，使用 `JdbcTemplate` 并以
`Map<String, Object>` 接收查询结果。本次改造将六个有状态服务统一调整为：

```text
Controller（请求 DTO / 响应 VO）
        ↓
Service（业务规则、事务、Entity/VO 转换）
        ↓
Mapper（MyBatis-Plus BaseMapper + 必要的定制 SQL）
        ↓
Entity（仅属于当前服务和当前数据库）
```

改造后，业务 Service 不再直接拼写 SQL，也不再通过字段名字符串读取数据库行。实体类只在
所属微服务内部使用，不放进 `medicine-cloud-contracts`，避免把数据库表结构变成跨服务契约。

## 2. 技术选择

- ORM 基础：MyBatis-Plus `3.5.17`。
- 通用单表写入：使用 `BaseMapper` 的 `insert`、`updateById` 等方法。
- 业务原子操作：库存预占、订单状态流转、配送状态流转等仍保留显式 SQL，并集中放在
  Mapper 注解中。ORM 不能替代并发条件和状态机约束。
- 字段映射：开启 `map-underscore-to-camel-case`，数据库下划线字段映射到 Java 驼峰属性。
- 对外响应：Controller 返回专用 View/VO，不直接暴露 Entity。
- 服务间调用：继续使用 `medicine-cloud-contracts` 中的 Feign DTO，禁止传递 Entity。

## 3. 各服务改造范围

| 服务 | Entity | Mapper | 主要响应模型 |
| --- | --- | --- | --- |
| account | 用户、管理员、骑手、地址 | 账号查询、登录时间、地址归属与默认地址操作 | `UserAccountView`、`AdminAccountView`、`RiderAccountView`、`AddressView` |
| catalog | 分类、SPU、SKU、分类关系、图片 | 药品检索、分类关联、图片元数据和管理 CRUD | `DrugSpuView`、`DrugSkuView`、`DrugDetailView`、`CategoryView` |
| inventory | 库存、预占单、预占明细、库存流水 | 原子预占/确认/释放/回库、预警与流水查询 | `InventorySkuView`、`InventoryChangeView` |
| order | 购物车、订单、订单明细、Outbox 事件 | 购物车归属、幂等订单、状态流转和统计 | `CartView`、`OrderView`、`CheckoutPreviewView`、`OrderStatsView` |
| delivery | 骑手状态、配送任务、配送事件 | 派单、接单、拒单、配送状态机与统计 | `RiderStateView`、`DeliveryTaskView`、`DeliveryEventView` |
| ai-chat | AI 会话、AI 消息 | 会话归属、请求幂等、最近上下文和消息分页 | `ConversationView`、`MessageView`、`SendMessageView` |

每个服务的代码都按以下目录组织：

```text
src/main/java/com/medicine/cloud/{domain}/
├─ entity/      数据库实体，只在本服务内部使用
├─ mapper/      MyBatis-Plus Mapper 和定制 SQL
├─ service/     业务事务及 Entity/VO 转换
├─ vo/          返回给前端或内部接口的类型
├─ dto/         本服务接收的请求类型（已定义的接口）
└─ controller/  HTTP 接口
```

应用入口使用 `@MapperScan` 注册 Mapper；各服务的 `application.yml` 保存统一的
MyBatis-Plus 配置。父工程集中管理 MyBatis-Plus 和 Lombok 版本。

## 4. 为什么不是所有 `Map` 都删除

本次清理的是“用 Map 代替数据库实体”的做法。以下动态数据仍允许使用 Map：

- Python Agent 返回的 `structuredContent`，其结构随工具类型变化；数据库中以 JSON 保存，
  对外再解析为动态对象。
- RabbitMQ 领域事件的扩展载荷。
- Dashboard 对多个服务统计结果的聚合和降级标记。
- 少数尚未升级的管理端请求体和过渡期 Feign 客户端。
- 登录响应中按 user/admin/rider 角色变化的账户包装字段。

这些 Map 位于协议或动态 JSON 边界，不是数据库查询行。后续如果某个动态结构稳定，应继续
提取成明确 DTO；不应为了“零 Map”而制造大量无业务含义的包装类。

## 5. 关键设计取舍

### 5.1 Entity 不跨服务共享

微服务拆分后，即使两个服务目前字段相似，也不能共享同一个 Entity。Entity 代表某一服务对
自己数据库的持久化模型；跨服务共享后，一方改表就会迫使其他服务同步发布，重新形成单体耦合。
跨服务只共享契约 DTO，必要时由调用方维护本地快照或投影。

### 5.2 MyBatis-Plus 与手写 SQL并存

MyBatis-Plus 用于减少重复 CRUD，但库存和状态机更新必须在 SQL 的 `WHERE` 中同时校验当前
库存、锁定量、版本或旧状态，才能保证并发安全。因此这些操作保留定制 Mapper 方法，而不是
先查询 Entity、在 Java 中判断后再无条件更新。

### 5.3 Entity 与 View 分离

Entity 可能包含密码哈希、逻辑删除、版本号、二进制图片等不应暴露的字段。由 Service 转为
View 后再返回，可以稳定前端契约，也能避免未来表结构变化直接影响调用方。

## 6. 验证记录

2026-10-22 已完成：

- account、catalog、inventory、order、delivery、ai-chat 六个服务分别 Maven 构建通过。
- `medicine-cloud` 11 个 Reactor 模块执行 `mvn test`，结果为 `BUILD SUCCESS`。
- 静态扫描未发现业务代码继续使用 `JdbcTemplate`、`queryForList`、`queryForMap` 或
  `queryForObject`。
- 手写 `SELECT/INSERT/UPDATE/DELETE` 均位于各领域的 `mapper` 包。

当前自动化测试仍以编译和网关单元测试为主。由于本机 Docker Linux Engine 未运行，本轮未
完成真实 MySQL 上的 Flyway + Mapper SQL 集成验证，不能把“编译成功”等同于“数据库联调完成”。

## 7. 后续建议

1. 启动 Docker Desktop 后运行六库 Flyway，并完成登录、药品、加购、下单、退款、派单、
   配送和 AI 会话的端到端回归。
2. 为 Mapper 增加 Testcontainers MySQL 集成测试，重点覆盖动态查询、JSON 字段和状态条件更新。
3. 将剩余管理请求 `Map` 改为带校验注解的 Command/DTO。
4. 将 Dashboard 和仍使用通用 Map 的 Feign 返回值升级为稳定的契约 DTO。
5. 增加 MyBatis-Plus 分页插件，逐步替换手写 `LIMIT/OFFSET`，并为分页上限做统一约束。

