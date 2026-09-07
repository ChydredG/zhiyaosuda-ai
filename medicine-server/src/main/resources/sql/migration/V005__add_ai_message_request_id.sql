USE `zysd`;

-- 为前端每次发送 AI 消息生成的 requestId 提供持久化字段。
-- 同一轮请求产生的 USER 和 ASSISTANT 消息共用 request_id，
-- 因此唯一约束需要同时包含 role，允许这一轮各保存一条用户消息和助手消息。
ALTER TABLE `ai_message`
    ADD COLUMN `request_id` VARCHAR(64) NULL COMMENT '前端请求唯一编号，用于幂等处理和链路追踪' AFTER `conversation_id`,
    ADD UNIQUE KEY `uk_ai_message_request_role` (`conversation_id`, `request_id`, `role`);
