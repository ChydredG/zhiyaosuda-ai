# 智药速达 · Zhiyaosuda AI

智药速达是一个医药零售与配送项目。用户可以查询商品和本人订单，客服与药师可以在管理端接待咨询，骑手可以接单和更新配送进度。AI 助手负责识别诉求和调用只读工具，Java 服务负责鉴权、复核和保存会话。

## 从一个仓库启动微服务和 Agent

克隆一次即可获得三个 Vue 3 前端、Java 微服务和 [Python Agent](medicine-agent/README.md)。下面的命令从仓库根目录执行，适用于已安装 JDK 8、Maven 和 Docker Compose 的本地开发环境。

```powershell
foreach ($module in @('medicine-cloud', 'medicine-agent')) {
    if (-not (Test-Path "$module/.env")) {
        Copy-Item "$module/.env.example" "$module/.env"
    }
}
Set-Location ./medicine-cloud
.\scripts\build-container-images.ps1
.\scripts\start-containerized-services.ps1
```

示例配置使用 `mock` 模式，无需模型密钥。启动后可检查 [Agent 健康状态](http://127.0.0.1:8090/internal/health)。前端依赖、端口和本地 JAR 启动方式见[微服务说明](medicine-cloud/README.md)。

示例账号、密码和内部令牌仅用于本地开发。请勿将默认环境直接暴露到公网。自定义凭据只放在本机的 `.env` 中。

## 项目结构

- [`medicine-agent`](medicine-agent/) 包含 FastAPI 服务、工具编排、意图路由、离线评测和测试。

- `medicine-common`：统一结果、上下文、异常和公共工具。
- `medicine-pojo`：Entity、DTO、Query、VO。
- `medicine-server`：Java 8 + Spring Boot 2.7.3 主后端。
- `medicine-cloud`：在单体旁新增的独立微服务后端，包含网关、7 个业务服务、公共模块、契约、部署与迁移脚本；不覆盖单体。
- `medicine-admin-vue3`：Vue 3 + JavaScript + Vue CLI 的管理端 PC 网页。
- `medicine-user-vue3`：Vue 3 + JavaScript + Vue CLI 的用户端响应式网页。
- `medicine-rider-vue3`：Vue 3 + JavaScript + Vue CLI 的骑手端，移动优先并兼容 PC。
- `contracts`：Java 与 Python AI 服务之间的 JSON 契约。
- `docs`：项目背景、需求、流程、数据库、接口、Agent 与其他设计文档。

## AI 咨询

[全阶段改造清单](docs/26-AI全阶段改造清单.md)汇总了功能、验收结果和已知限制。

整轮复核、精确规格与会话并发保护详见[第一阶段改造与验证](docs/20-AI第一阶段改造与验证.md)。

[2.2 服务入口与路由验收](docs/21-AI服务入口与路由验收.md)说明如何在隔离环境验证客服、药师和医师分流。新功能默认关闭。

[第三阶段本人订单与真人接待验收](docs/24-AI本人订单与真人接待验收.md)记录订单摘要、客服及药师工作台、医师独立入口、模拟验收与回退步骤。真实医师接诊未开通。

[第四阶段资料检索与持续评测](docs/25-AI资料检索与持续评测.md)记录说明书与平台帮助的审核和撤回、FAQ 检索对照、流程版本及接待统计。资料引用默认关闭。

## 项目文档

设计文档已按主题拆分，统一入口为 [docs/README.md](docs/README.md)。原
[AI药品外卖项目实现文档.md](AI药品外卖项目实现文档.md) 作为兼容索引保留。

## 单体后端快速验证

```powershell
mvn -pl medicine-server -am clean package
java -jar medicine-server/target/medicine-server-1.0.0-SNAPSHOT.jar
```

默认使用 `local-no-db` profile，因此骨架健康接口可以在没有 MySQL 的情况下启动：

```text
GET http://localhost:8080/api/common/health
```

## 数据库与基础 CRUD

当前 MVP 使用 MySQL 8 数据库 `zysd`，按 V001～V009 顺序迁移后包含 16 张核心表。
完整结构参见 [数据库设计](docs/04-数据库设计.md)，迁移脚本位于：

```text
medicine-server/src/main/resources/sql/migration/
```

全新数据库使用 `scripts/initialize-database.ps1`，已有 V001～V004 开发库使用
`scripts/upgrade-database.ps1` 补齐 V005～V009。开发环境启动时会校验关键表和字段，迁移缺失时直接给出升级提示，
避免在“我的订单”等业务请求中才出现服务器内部错误。

按 `.env.example` 设置所需环境变量后，启用 `dev` profile：

```powershell
$env:MEDICINE_MYSQL_DATABASE='zysd'
$env:MEDICINE_MYSQL_USERNAME='root'
$env:MEDICINE_MYSQL_PASSWORD='root'
$env:SPRING_PROFILES_ACTIVE='dev'
java -jar medicine-server/target/medicine-server-1.0.0-SNAPSHOT.jar
```

药品分类、SPU、SKU 等基础资源通过 MyBatis-Plus 提供管理接口，常见形式如下：

```text
POST   /api/admin/{resource}
GET    /api/admin/{resource}/{id}
GET    /api/admin/{resource}/page?current=1&size=20
PUT    /api/admin/{resource}/{id}
DELETE /api/admin/{resource}/{id}
```

接口层已与数据库实体解耦：`POST`、`PUT` 使用各资源对应的 `DTO` 接收白名单字段，详情、
分页和写入结果统一返回 `VO`；分页外层使用 `PageVO<VO>`。Entity 只在 Mapper/Service 持久化层流转，
主键、审计时间和逻辑删除字段不能通过请求 DTO 直接写入，管理员及用户密码哈希不会出现在响应 VO 中。

订单、购物车、地址、骑手配送和 AI 会话使用带鉴权、归属校验及业务规则的专用接口，
不能通过通用 CRUD 任意修改状态。当前已实现模拟付款与退款、订单快照、原子扣库存、
配送事件和库存流水。真实支付、生产短信和药品批次仍未实现。Python Agent 接入的是微服务版。
可调用接口及边界见[后端接口实现手册](docs/10-后端接口实现手册.md)。

进入业务开发后，先启动基础设施，再切换到 `dev` profile：

```powershell
docker compose up -d
$env:SPRING_PROFILES_ACTIVE='dev'
java -jar medicine-server/target/medicine-server-1.0.0-SNAPSHOT.jar
```

## 微服务后端

微服务版入口见 [medicine-cloud/README.md](medicine-cloud/README.md)，完整拆分边界、数据库
归属、调用流程、单体数据迁移和回滚方案见
[微服务拆分实施说明](docs/15-微服务拆分实施说明.md)。微服务网关默认端口为 `9000`，
单体仍使用 `8080`，两套工程可以独立编译。

微服务版六个有状态服务已经使用 MyBatis-Plus，并按服务隔离 Entity、Mapper 与 View；
业务 Service 不再以 `JdbcTemplate + Map` 操作数据库。改造范围和后续联调项见
[微服务 MyBatis-Plus 持久化改造说明](docs/16-微服务MyBatis-Plus持久化改造说明.md)。

阶段四、五已经补齐订单 Transactional Outbox、RabbitMQ 消费幂等/重试/DLQ、库存预占
超时释放、异常订单对账，以及网关限流、Feign 熔断、请求 ID、Prometheus/Grafana 和
Zipkin。本次实现与验收记录见
[微服务阶段四与阶段五实施说明](docs/18-微服务阶段四与阶段五实施说明.md)。

阶段七已经将网关和 7 个业务服务接入 Docker Compose `apps` Profile，同时保留本地 JAR
调试模式。镜像构建、容器网络、安全约束、资源限制和验收记录见
[微服务阶段七业务服务容器化说明](docs/19-微服务阶段七业务服务容器化说明.md)。

## 前端

分别进入 `medicine-admin-vue3`、`medicine-user-vue3` 和 `medicine-rider-vue3` 执行：

```powershell
npm install
npm run serve
```

管理端默认端口 `8081`，用户端 `8082`，骑手端 `8083`；当前开发代理均指向微服务网关
`9000`。如需回退单体，再将代理目标切回 `8080`。
