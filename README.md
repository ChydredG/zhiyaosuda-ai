# 智药速达前后端

智药速达的业务平台工程，包含：

- `medicine-common`：统一结果、上下文、异常和公共工具。
- `medicine-pojo`：Entity、DTO、Query、VO。
- `medicine-server`：Java 8 + Spring Boot 2.7.3 主后端。
- `medicine-admin-vue3`：Vue 3 + JavaScript + Vue CLI 的管理端 PC 网页。
- `medicine-user-vue3`：Vue 3 + JavaScript + Vue CLI 的用户端响应式网页。
- `medicine-rider-vue3`：Vue 3 + JavaScript + Vue CLI 的骑手端，移动优先并兼容 PC。
- `contracts`：Java 与 Python AI 服务之间的 JSON 契约。
- `docs`：项目背景、需求、流程、数据库、接口、Agent 与其他设计文档。

## 项目文档

设计文档已按主题拆分，统一入口为 [docs/README.md](docs/README.md)。原
[AI药品外卖项目实现文档.md](AI药品外卖项目实现文档.md) 作为兼容索引保留。

## 后端快速验证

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
配送事件和库存流水；真实支付、生产短信、药品批次和完整 Python Agent 服务仍未实现。
可调用接口及边界见[后端接口实现手册](docs/10-后端接口实现手册.md)。

进入业务开发后，先启动基础设施，再切换到 `dev` profile：

```powershell
docker compose up -d
$env:SPRING_PROFILES_ACTIVE='dev'
java -jar medicine-server/target/medicine-server-1.0.0-SNAPSHOT.jar
```

## 前端

分别进入 `medicine-admin-vue3`、`medicine-user-vue3` 和 `medicine-rider-vue3` 执行：

```powershell
npm install
npm run serve
```

管理端默认端口 `8081`，用户端 `8082`，骑手端 `8083`；开发代理均指向 Java 后端 `8080`。
