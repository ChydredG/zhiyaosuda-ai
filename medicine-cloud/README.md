# 智药速达微服务后端

`medicine-cloud` 是在原有单体后端旁边新增的独立微服务工程。它有自己的 Maven 聚合
`pom.xml`，没有加入上层单体工程的模块列表，也不会覆盖 `medicine-common`、
`medicine-pojo`、`medicine-server`。

详细的服务边界、数据迁移和切换方案见
[微服务拆分实施说明](../docs/15-微服务拆分实施说明.md)。
持久化分层和 MyBatis-Plus 改造细节见
[微服务 MyBatis-Plus 持久化改造说明](../docs/16-微服务MyBatis-Plus持久化改造说明.md)。
可靠消息、补偿和可观测性见
[微服务阶段四与阶段五实施说明](../docs/18-微服务阶段四与阶段五实施说明.md)。
业务服务容器化见
[微服务阶段七业务服务容器化说明](../docs/19-微服务阶段七业务服务容器化说明.md)。

## 工程结构

| 模块 | 端口 | 职责 |
| --- | ---: | --- |
| `medicine-cloud-gateway` | 9000 | 唯一浏览器入口、Redis Token 校验、身份头注入和路由 |
| `medicine-account-service` | 9101 | 用户/管理员/骑手账号、短信登录、地址 |
| `medicine-catalog-service` | 9102 | 分类、SPU、SKU 基础资料、图片、AI 只读药品工具 |
| `medicine-inventory-service` | 9103 | 可售库存、预占、确认、释放、回库、库存流水及目录展示信息聚合 |
| `medicine-order-service` | 9104 | 购物车、订单、模拟支付/退款和订单事件 |
| `medicine-delivery-service` | 9105 | 骑手状态、派单、接单、配送状态和轨迹 |
| `medicine-ai-chat-service` | 9106 | AI 会话、消息、幂等请求和 Python Agent 调用 |
| `medicine-dashboard-service` | 9107 | 聚合各服务统计数据 |
| `medicine-cloud-common` | — | 统一响应、异常、可信网关/内部请求校验 |
| `medicine-cloud-contracts` | — | Feign 服务间 DTO 契约 |

服务注册和发现使用 Nacos；服务间同步调用使用 OpenFeign + Spring Cloud LoadBalancer；
登录态使用 Redis；订单领域事件发送至 RabbitMQ；六个业务服务分别拥有独立 MySQL
数据库。浏览器仍使用原来的 `/api/user`、`/api/admin`、`/api/rider` 路径，只需将前端
代理目标从 `8080` 改为网关 `9000`。

六个有状态服务统一使用 MyBatis-Plus。每个服务在自己的 `entity`、`mapper`、`view`
目录维护持久化实体、Mapper 和响应模型；Service 不再使用 `JdbcTemplate` 或数据库行
`Map`。库存、订单和配送的并发状态更新仍通过 Mapper 中的定制 SQL 保证原子条件。

## 本地启动

准备 JDK 8、Maven 3.8+ 和 Docker Desktop（含 Compose）。首次运行时，从仓库根目录复制本地配置。已有配置会保留。Agent 示例默认使用 mock 模式。

```powershell
foreach ($module in @('medicine-cloud', 'medicine-agent')) {
    if (-not (Test-Path "$module/.env")) {
        Copy-Item "$module/.env.example" "$module/.env"
    }
}
```

三个 Vue 前端需要 Node.js 和 npm。首次启动时，在仓库根目录执行以下命令。

```powershell
foreach ($frontend in @('medicine-user-vue3', 'medicine-admin-vue3', 'medicine-rider-vue3')) {
    npm --prefix $frontend ci
}
```

### 方式一：基础设施容器 + 本地 JAR

```powershell
Set-Location ./medicine-cloud
.\scripts\start-infrastructure.ps1
.\scripts\build.ps1
.\scripts\start-services.ps1
.\scripts\start-frontends.ps1
```

### 方式二：Java 微服务与 Python Agent 容器化

`apps` Compose Profile 包含网关、7 个业务服务和 [Python Agent](../medicine-agent/README.md)。未指定该 Profile 时，原来的
`start-infrastructure.ps1` 仍只启动基础设施和观测组件。

```powershell
Set-Location ./medicine-cloud
.\scripts\stop-services.ps1
.\scripts\build-container-images.ps1
.\scripts\start-containerized-services.ps1
.\scripts\start-frontends.ps1
```

首次启动或 Java 代码修改后先执行上面的镜像构建脚本。已有最新 Java 制品时，也可以执行：

```powershell
.\scripts\start-containerized-services.ps1 -Build
```

本地 JAR 和容器不能同时运行，因为两者都会使用 `9000`、`9101`～`9107`。容器模式中，
MySQL、Redis、RabbitMQ、Nacos、Zipkin 使用 Compose 服务名和容器端口；AI Chat 容器通过
`http://medicine-agent:8090` 调用同一 Compose 网络中的 Python Agent。请先停止占用 8090 的本地 Agent。

停止业务容器但保留基础设施和数据卷：

```powershell
.\scripts\stop-containerized-services.ps1
# 同时删除已停止的业务容器，但保留镜像、基础设施和数据卷
.\scripts\stop-containerized-services.ps1 -Remove
```

镜像默认基于 `public.ecr.aws/amazoncorretto/amazoncorretto:8`，可用
`MEDICINE_JAVA_RUNTIME_IMAGE` 指向企业镜像仓库或已经预拉取的兼容 Java 8 镜像。

仅在方式一中，需按 [Agent 依赖安装说明](../medicine-agent/README.md)准备 Python 环境，再从仓库根目录启动本机 Agent。后台 mock 模式不会调用付费模型。

```powershell
Set-Location ./medicine-agent
.\scripts\start-background.ps1 -Mock
```

首次启动时，各服务通过 Flyway 自动创建自己的表。常用入口：

- 网关：`http://127.0.0.1:9000`
- 管理端：`http://127.0.0.1:8081`
- 用户端：`http://127.0.0.1:8082`
- 骑手端：`http://127.0.0.1:8083`
- Python Agent：`http://127.0.0.1:8090/internal/health`
- Nacos：`http://127.0.0.1:8848/nacos`
- RabbitMQ 管理台：`http://127.0.0.1:15673`（本地默认账号 `medicine`）
- Prometheus：`http://127.0.0.1:9090`
- Grafana：`http://127.0.0.1:3000`（本地默认账号 `admin`）
- Zipkin：`http://127.0.0.1:9411`
- Actuator：`http://127.0.0.1:{服务端口}/actuator/health`

Spring Boot 可执行包统一使用 `*-runtime.jar` 后缀；不带 classifier 的 JAR 是供 Maven
模块依赖使用的普通包。`scripts/start-services.ps1` 会启动 runtime JAR，避免 Windows 上
旧进程占用普通 JAR 时影响下一次打包。

全新空库的本地管理员由账号服务 `V2` 创建：账号 `admin`、密码 `Admin@123`。从当前单体
`zysd` 迁移后会保留单体密码，本次本地迁移环境为 `admin / Admin@123456`。这些凭据只能
用于本机开发，共享环境必须删除或修改密码。

本次联调还通过管理接口创建了骑手 `本地测试骑手 / 13900000001`；开发环境开启模拟短信，
登录页获取验证码后使用接口返回的调试验证码登录。

停止 Java 服务：

```powershell
.\scripts\stop-services.ps1
```

在 `medicine-cloud` 目录停止前端。最后两行仅适用于方式一中单独启动的 Agent。

```powershell
.\scripts\stop-frontends.ps1
Set-Location ../medicine-agent
.\scripts\stop-background.ps1
```

停止基础设施但保留数据卷：

```powershell
docker compose --env-file .env -f deploy\docker-compose.yml down
```

## 从单体数据库迁移

迁移脚本位于 `deploy/mysql/migrate-from-monolith.sql`。先备份 `zysd`，让六个数据库服务
至少启动一次以完成 Flyway 建表，暂停旧系统写入，再执行：

```powershell
Get-Content -Raw -Encoding UTF8 .\deploy\mysql\migrate-from-monolith.sql |
  docker exec -i -e MYSQL_PWD=medicine_dev_password medicine-cloud-mysql mysql -uroot

Get-Content -Raw -Encoding UTF8 .\deploy\mysql\verify-migration.sql |
  docker exec -i -e MYSQL_PWD=medicine_dev_password medicine-cloud-mysql mysql -uroot
```

请把示例密码替换为 `.env` 中的实际目标库密码。迁移脚本不会删除或修改 `zysd`；校验脚本
只读检查表级数量、关键汇总、源主键缺失、孤儿记录、Flyway 历史表和自增序列，所有
`delta` 与 `issue_count` 都应为 0，再将前端代理切到 `9000`。不要在单体和微服务同时接收
写流量，当前版本未实现双写同步。

## 当前工程边界

- 已完成独立模块、网关鉴权、Nacos 注册发现、Feign 内部调用、分库 Flyway、库存预占与
  补偿、配送状态机、AI 会话及原前端主要 API 的兼容实现。
- 订单状态和 `outbox_event` 在同一数据库事务写入；后台 Relay 使用 Publisher Confirm、
  mandatory return、指数退避和 DEAD 状态实现可靠发布。配送消费者使用 Inbox 主键去重，
  失败消息重试 3 次后进入 DLQ。
- 库存服务会释放过期预占；订单服务会对 `INVENTORY_EXCEPTION` 订单查询预占状态并自动
  确认、支付或关闭。
- 网关使用 Redis 令牌桶按用户/角色/IP 限流；Feign 已配置超时和 Resilience4j 熔断；
  `X-Request-Id`、Sleuth/Zipkin、Micrometer/Prometheus/Grafana 已接入。
- 网关与 7 个业务服务已经支持 Compose `apps` Profile 容器运行；容器使用非 root UID、
  只读根文件系统、`no-new-privileges`、健康检查、资源上限和日志轮转。
- Maven 8 项微服务测试、全量打包、Docker 基础设施、六库 Flyway、单体数据迁移、8 个
  Nacos 服务、三个前端代理以及登录、目录、购物车、下单、退款、配送、AI mock、消息
  幂等/DLQ和可观测性已于 2026-10-24 验证通过；8 个业务容器已于 2026-10-25 完成运行验收。
- 真实支付、生产短信、集中日志、告警通知、生产级密钥托管/Nacos 集群和 Kubernetes
  部署仍未实现，当前交付是本地开发与实习项目级微服务基线，不宣称生产就绪。
