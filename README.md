# 智药速达前后端

智药速达的业务平台工程，包含：

- `medicine-common`：统一结果、上下文、异常和公共工具。
- `medicine-pojo`：Entity、DTO、Query、VO。
- `medicine-server`：Java 8 + Spring Boot 2.7.3 主后端。
- `medicine-admin-vue3`：Vue 3 + JavaScript + Vue CLI 的管理端 PC 网页。
- `medicine-user-vue3`：Vue 3 + JavaScript + Vue CLI 的用户端 PC 网页。
- `contracts`：Java 与 Python AI 服务之间的 JSON 契约。
- `docs`：项目背景、需求、流程、数据库、接口、Agent 与其他设计文档。

## 项目文档

设计文档已按主题拆分，统一入口为 [docs/README.md](docs/README.md)。原
[AI药品外卖项目实现文档.md](AI药品外卖项目实现文档.md) 作为兼容索引保留。

## 后端快速验证

```powershell
mvn -pl medicine-server -am clean package
mvn -pl medicine-server -am spring-boot:run
```

默认使用 `local-no-db` profile，因此骨架健康接口可以在没有 MySQL 的情况下启动：

```text
GET http://localhost:8080/api/common/health
```

## 数据库与基础 CRUD

当前 MVP 使用 MySQL 8 数据库 `zysd`，按 V001～V006 顺序迁移后包含 14 张核心表。
完整结构参见 [数据库设计](docs/04-数据库设计.md)，迁移脚本位于：

```text
medicine-server/src/main/resources/sql/migration/
```

按 `.env.example` 设置所需环境变量后，启用 `dev` profile：

```powershell
$env:MEDICINE_MYSQL_DATABASE='zysd'
$env:MEDICINE_MYSQL_USERNAME='root'
$env:MEDICINE_MYSQL_PASSWORD='root'
$env:SPRING_PROFILES_ACTIVE='dev'
mvn -pl medicine-server -am spring-boot:run
```

基础资料使用 MyBatis-Plus CRUD；订单、退款、骑手和用户资源使用专用业务接口。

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

资源包括管理员、用户、地址、药品分类、SPU、SKU、药品分类关联、药品图片、购物车、
订单/明细、骑手以及 AI 会话/消息。当前已实现用户订单确认即模拟付款、全额模拟退款、
库存锁定/释放/正式扣减，以及管理端备货、骑手指派和送达闭环；真实支付和药品批次属于后续阶段。

进入业务开发后，先启动基础设施，再切换到 `dev` profile：

```powershell
docker compose up -d
$env:SPRING_PROFILES_ACTIVE='dev'
mvn -pl medicine-server -am spring-boot:run
```

## 前端

分别进入两个前端目录执行：

```powershell
npm install
npm run serve
```

管理端默认端口 `8081`，用户端默认端口 `8082`，开发代理指向 Java 后端 `8080`。
