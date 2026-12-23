-- Database-clock lease. ai_conversation.version is the fencing token.
ALTER TABLE ai_conversation ADD COLUMN round_until DATETIME(3) NULL;
