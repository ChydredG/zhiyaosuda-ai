# 数据库脚本

数据库名称为 `zysd`。迁移脚本必须按编号顺序执行：

- `V001__init_zysd_schema.sql`：历史 16 表初始化基线。
- `V002__simplify_to_13_tables.sql`：迁移数据并调整为当前 13 表结构。

V002 将品牌和说明书合并到 SPU，将库存合并到 SKU，增加药品分类关联和图片表，并移除
员工、健康档案、安全规则、支付和独立库存等当前阶段不需要的结构。完整方案参见仓库根目录
`docs/04-数据库设计.md`。

脚本面向 MySQL 8.0+，使用 `utf8mb4` 和 InnoDB。V001 支持安全重复执行；V002 是一次性结构
迁移，不应重复执行。药品批次、支付和多管理员权限在对应功能开发时通过新的顺序迁移添加。

命令行导入示例：

```bash
mysql -uroot -p < V001__init_zysd_schema.sql
mysql -uroot -p < V002__simplify_to_13_tables.sql
```
