-- =============================================================
-- SmartAG 整合扩展脚本（增量、可重复执行、不删除任何已有数据）
-- 目标：把老师前端需要的 crop / farming 相关表补进 greenhouse_management 库
-- 注意：老师的 greenhouse_management.sql 开头是 DROP TABLE，不能直接执行，
--       否则会清掉现有 user / sensor_data / greenhouse / alert_record 数据。
-- =============================================================
USE greenhouse_management;
SET NAMES utf8mb4;

-- ---------- 1. greenhouse 表补两列（幂等：不存在才加） ----------
DROP PROCEDURE IF EXISTS add_column_if_missing;
DELIMITER $$
CREATE PROCEDURE add_column_if_missing(
    IN tbl VARCHAR(64), IN col VARCHAR(64), IN ddl VARCHAR(255))
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tbl AND COLUMN_NAME = col) THEN
        SET @s = CONCAT('ALTER TABLE `', tbl, '` ADD COLUMN ', ddl);
        PREPARE stmt FROM @s;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

CALL add_column_if_missing('greenhouse', 'crop_id',  '`crop_id` int DEFAULT NULL COMMENT ''当前种植的果蔬编号''');
CALL add_column_if_missing('greenhouse', 'batch_id', '`batch_id` int DEFAULT NULL COMMENT ''当前果蔬批次编号''');
DROP PROCEDURE IF EXISTS add_column_if_missing;

-- ---------- 2. 果蔬种类表 ----------
CREATE TABLE IF NOT EXISTS `crop_species` (
    `crop_id` int NOT NULL AUTO_INCREMENT COMMENT '果蔬编号',
    `crop_name` varchar(100) NOT NULL COMMENT '果蔬名称',
    `total_growth_days` int NOT NULL COMMENT '种植总时长(天)',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`crop_id`),
    UNIQUE KEY `uk_crop_name` (`crop_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='果蔬种类表';

-- ---------- 3. 果蔬生长阶段表 ----------
CREATE TABLE IF NOT EXISTS `crop_growth_stages` (
    `id` int NOT NULL AUTO_INCREMENT,
    `crop_id` int NOT NULL COMMENT '果蔬编号',
    `stage_order` int NOT NULL COMMENT '阶段顺序(1,2,3...)',
    `stage_name` varchar(100) NOT NULL COMMENT '阶段名称',
    `duration_days` int NOT NULL COMMENT '阶段时长(天)',
    PRIMARY KEY (`id`),
    KEY `idx_crop_id` (`crop_id`),
    KEY `idx_stage_order` (`stage_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='果蔬生长阶段表';

-- ---------- 4. 果蔬批次表 ----------
CREATE TABLE IF NOT EXISTS `crop_batch` (
    `batch_id` int NOT NULL AUTO_INCREMENT COMMENT '批次编号',
    `crop_id` int NOT NULL COMMENT '果蔬编号',
    `crop_name` varchar(100) NOT NULL COMMENT '果蔬名称',
    `greenhouse_id` int NOT NULL COMMENT '大棚编号',
    `planting_date` datetime NOT NULL COMMENT '种植日期',
    `harvest_date` datetime DEFAULT NULL COMMENT '结束(收获)日期',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`batch_id`),
    KEY `idx_crop_id` (`crop_id`),
    KEY `idx_greenhouse_id` (`greenhouse_id`),
    KEY `idx_planting_date` (`planting_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='果蔬批次记录表';

-- ---------- 5. 作物环境阈值表 ----------
CREATE TABLE IF NOT EXISTS `crop_threshold` (
    `id` int NOT NULL AUTO_INCREMENT,
    `crop_id` int NOT NULL COMMENT '果蔬编号',
    `parameter_name` varchar(50) NOT NULL COMMENT '参数名称(temperature/humidity_air/...)',
    `threshold_level` int NOT NULL COMMENT '阈值等级(1-4)',
    `threshold_value` float NOT NULL COMMENT '阈值数值',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_crop_parameter` (`crop_id`, `parameter_name`, `threshold_level`),
    KEY `idx_crop_id` (`crop_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='作物环境阈值表';

-- ---------- 6. 农事操作记录表 ----------
CREATE TABLE IF NOT EXISTS `farming_operation` (
    `id` int NOT NULL AUTO_INCREMENT,
    `greenhouse_id` int NOT NULL,
    `crop_id` int DEFAULT NULL COMMENT '果蔬编号',
    `batch_id` int DEFAULT NULL COMMENT '果蔬批次',
    `operation_name` varchar(100) NOT NULL COMMENT '农事名称',
    `operation_details` text COMMENT '农事详情',
    `image_url` varchar(500) DEFAULT NULL COMMENT '图片链接',
    `operation_time` datetime NOT NULL COMMENT '农事时间',
    `user_id` varchar(50) NOT NULL COMMENT '执行人(操作人)编号',
    `user_name` varchar(50) NOT NULL COMMENT '执行人姓名',
    `assigner_id` varchar(50) DEFAULT NULL COMMENT '指派人编号，为空表示自己新增的记录',
    `deadline` datetime DEFAULT NULL COMMENT '指派任务截止日期',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_greenhouse_id` (`greenhouse_id`),
    KEY `idx_operation_time` (`operation_time`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_assigner_id` (`assigner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='农事操作记录表';

-- =============================================================
-- 7. 初始化演示数据（幂等：已存在则不重复插入）
-- =============================================================
INSERT INTO `crop_species` (`crop_id`, `crop_name`, `total_growth_days`) VALUES
    (1, '西红柿', 120),
    (2, '黄瓜', 90)
ON DUPLICATE KEY UPDATE `crop_name` = VALUES(`crop_name`);

INSERT INTO `crop_growth_stages` (`crop_id`, `stage_order`, `stage_name`, `duration_days`)
SELECT * FROM (
    SELECT 1 AS a, 1 AS b, '播种期' AS c, 10 AS d UNION ALL
    SELECT 1, 2, '幼苗期', 20 UNION ALL
    SELECT 1, 3, '开花期', 30 UNION ALL
    SELECT 1, 4, '结果期', 60 UNION ALL
    SELECT 2, 1, '播种期',  7 UNION ALL
    SELECT 2, 2, '苗期',   18 UNION ALL
    SELECT 2, 3, '抽蔓期', 25 UNION ALL
    SELECT 2, 4, '结果期', 40
) t
WHERE NOT EXISTS (SELECT 1 FROM `crop_growth_stages`);

INSERT INTO `crop_threshold` (`crop_id`, `parameter_name`, `threshold_level`, `threshold_value`)
SELECT * FROM (
    SELECT 1 AS a, 'temperature' AS b, 1 AS c, 15 AS d UNION ALL
    SELECT 1, 'temperature', 2, 35 UNION ALL
    SELECT 1, 'humidity_air', 1, 40 UNION ALL
    SELECT 1, 'humidity_air', 2, 80 UNION ALL
    SELECT 1, 'light',        1, 1000 UNION ALL
    SELECT 1, 'light',        2, 50000 UNION ALL
    SELECT 1, 'co2',          1, 300 UNION ALL
    SELECT 1, 'co2',          2, 1500
) t
WHERE NOT EXISTS (SELECT 1 FROM `crop_threshold`);

-- 批次：1 号棚西红柿（45 天前种下），2 号棚黄瓜（20 天前种下）
INSERT IGNORE INTO `greenhouse` (`greenhouse_id`, `name`, `crop_id`, `batch_id`) VALUES
    (1, '1号棚', NULL, NULL),
    (2, '2号棚', NULL, NULL),
    (3, '3号棚', NULL, NULL);

INSERT INTO `crop_batch` (`batch_id`, `crop_id`, `crop_name`, `greenhouse_id`, `planting_date`, `harvest_date`)
VALUES
    (1, 1, '西红柿', 1, DATE_SUB(NOW(), INTERVAL 45 DAY), NULL),
    (2, 2, '黄瓜',   2, DATE_SUB(NOW(), INTERVAL 20 DAY), NULL)
ON DUPLICATE KEY UPDATE `crop_name` = VALUES(`crop_name`);

-- 把批次挂到大棚上（老师前端 /greenhouse/all 与生长阶段卡片依赖）
UPDATE `greenhouse` SET `crop_id` = 1, `batch_id` = 1 WHERE `greenhouse_id` = 1;
UPDATE `greenhouse` SET `crop_id` = 2, `batch_id` = 2 WHERE `greenhouse_id` = 2;

-- 农事记录示例（admin 自己新增的 + 一条指派给 zhangsan 的任务）
INSERT INTO `farming_operation`
    (`greenhouse_id`, `crop_id`, `batch_id`, `operation_name`, `operation_details`,
     `image_url`, `operation_time`, `user_id`, `user_name`, `assigner_id`, `deadline`)
SELECT 1, 1, 1, '浇水', '滴灌 30 分钟，土壤湿度回升到 55%', NULL,
       DATE_SUB(NOW(), INTERVAL 2 DAY), 'admin', '超级管理员', NULL, NULL
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `farming_operation` WHERE `operation_name` = '浇水' AND `greenhouse_id` = 1);

INSERT INTO `farming_operation`
    (`greenhouse_id`, `crop_id`, `batch_id`, `operation_name`, `operation_details`,
     `image_url`, `operation_time`, `user_id`, `user_name`, `assigner_id`, `deadline`)
SELECT 1, 1, 1, '施肥', '追加复合肥 5kg/亩', NULL,
       DATE_SUB(NOW(), INTERVAL 1 DAY), 'admin', '超级管理员', NULL, NULL
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `farming_operation` WHERE `operation_name` = '施肥' AND `greenhouse_id` = 1);

INSERT INTO `farming_operation`
    (`greenhouse_id`, `crop_id`, `batch_id`, `operation_name`, `operation_details`,
     `image_url`, `operation_time`, `user_id`, `user_name`, `assigner_id`, `deadline`)
SELECT 2, 2, 2, '整枝打杈', '黄瓜抽蔓期需要绑蔓整枝', NULL,
       NOW(), 'zhangsan', '张三', 'admin', DATE_ADD(NOW(), INTERVAL 3 DAY)
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `farming_operation` WHERE `operation_name` = '整枝打杈');
