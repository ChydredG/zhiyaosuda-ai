# 数据库脚本

数据库名称为 `zysd`。迁移脚本必须按编号顺序执行：

- `V001__init_zysd_schema.sql`：历史 16 表初始化基线。
- `V002__simplify_to_13_tables.sql`：迁移数据并调整为当前 13 表结构。
- `V003__store_drug_images_in_database.sql`：将药品图片改为 MySQL 二进制存储。
- `V004__initialize_admin_account.sql`：初始化 BCrypt 加密的本地管理员账号。
- `V005__add_ai_message_request_id.sql`：为 AI 消息增加幂等请求编号和联合唯一索引。
- `V006__add_rider_delivery.sql`：新增骑手账号表和订单配送状态、指派及异常字段。
- `V007__add_mock_payment_and_refund.sql`：新增订单模拟支付、退款金额、原因和时间字段。
- `V008__harden_delivery_and_inventory.sql`：增加骑手接单状态、配送事件轨迹和幂等库存流水。

V002 将品牌和说明书合并到 SPU，将库存合并到 SKU，增加药品分类关联和图片表，并移除
员工、健康档案、安全规则和独立库存等当前阶段不需要的结构。支付演示字段由 V007 增量加入。完整方案参见仓库根目录
`docs/04-数据库设计.md`。

脚本面向 MySQL 8.0+，使用 `utf8mb4` 和 InnoDB。V002、V003、V005 是一次性结构迁移，不应在
已有当前结构的数据库重复执行。药品批次、真实第三方支付和多管理员权限在对应功能开发时通过新的
顺序迁移添加。

推荐在仓库根目录使用 PowerShell 初始化全新数据库：

```powershell
$env:MEDICINE_MYSQL_PASSWORD = "你的本地密码"
.\scripts\initialize-database.ps1 -IncludeSeed
```

脚本会严格按 V001～V008 顺序执行，按需导入 S001 演示药品，并校验最终恰好存在 16 张
核心表。如果 `zysd` 已有数据表，脚本会立即停止，防止重复执行一次性迁移。密码只通过
参数或环境变量传入，不写入仓库。

旧工作区曾有另一份同编号的 `V006__add_mock_payment_and_rider_delivery.sql`，它的骑手字段
与当前 V006～V008 不兼容，已从 `main` 移除。若现有数据库执行过那份旧 V006，不要直接重放
当前脚本或单独套用 V007/V008；应先备份并核对 `orders`、`rider` 实际结构，再编写专门的
增量转换脚本。当前初始化脚本只适用于空库。

命令行导入示例：

```bash
mysql -uroot -p < V001__init_zysd_schema.sql
mysql -uroot -p < V002__simplify_to_13_tables.sql
mysql -uroot -p < V003__store_drug_images_in_database.sql
mysql -uroot -p < V004__initialize_admin_account.sql
mysql -uroot -p < V005__add_ai_message_request_id.sql
mysql -uroot -p < V006__add_rider_delivery.sql
mysql -uroot -p < V007__add_mock_payment_and_refund.sql
mysql -uroot -p < V008__harden_delivery_and_inventory.sql
```
