# 数据库脚本

数据库名称为 `zysd`。初始化脚本：

- `V001__init_zysd_schema.sql`：创建数据库和当前过渡实现使用的 16 张核心表。

确认后的目标结构为 14 表：`drug_brand` 合并到 `drug_spu.brand_name`，`drug_instruction`
合并到 `drug_spu.instruction_json`。V001 已经执行过，不能直接改写；正式调整时应新增迁移脚本，
完成数据回填和代码适配后再移除两张过渡表。完整方案参见 `docs/04-数据库设计.md`。

脚本面向 MySQL 8.0+，使用 `utf8mb4` 和 InnoDB。脚本通过 `CREATE DATABASE/TABLE IF NOT EXISTS`
支持安全重复执行，但不会修改已存在表的结构。完整设计中的细粒度权限、文件对象、
库存批次/流水、独立支付退款、配送、通知、RAG 知识库和处方等表，在对应功能开发时
再通过新的顺序迁移脚本添加，避免当前骨架过度设计。

命令行导入示例：

```bash
mysql -uroot -p < V001__init_zysd_schema.sql
```
