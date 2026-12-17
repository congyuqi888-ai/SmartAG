-- =============================================================
-- SmartAG AI 助手模块建表脚本（增量、可重复执行、不删任何数据）
-- 对应老师前端 AiAdvisor.vue 用到的 /api/ai/** 接口
-- 字符集统一 utf8mb4_0900_ai_ci（与本库 user 表一致，避免 JOIN 时 collation 冲突）
-- =============================================================
USE greenhouse_management;
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `conversation` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '对话编号',
    `user_id` varchar(50) NOT NULL COMMENT '所属用户',
    `title` varchar(200) DEFAULT NULL COMMENT '对话标题',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_update_time` (`update_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI对话记录表';

CREATE TABLE IF NOT EXISTS `conversation_message` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `conversation_id` bigint NOT NULL COMMENT '对话编号',
    `role` varchar(20) NOT NULL COMMENT '角色(user/assistant/system)',
    `content` longtext NOT NULL COMMENT '消息内容',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_conversation_id` (`conversation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='对话消息表';
