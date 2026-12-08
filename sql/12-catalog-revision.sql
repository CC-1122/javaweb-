-- 图鉴修订升级。请连接到目标课程数据库后执行，可重复运行。
SET @catalog_version_ddl = (
    SELECT IF(COUNT(*) = 0,
        'ALTER TABLE biz_species ADD COLUMN catalog_version INT NOT NULL DEFAULT 1 COMMENT ''档案编辑版本''',
        'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'biz_species' AND COLUMN_NAME = 'catalog_version'
);
PREPARE catalog_version_stmt FROM @catalog_version_ddl;
EXECUTE catalog_version_stmt;
DEALLOCATE PREPARE catalog_version_stmt;

CREATE TABLE IF NOT EXISTS `biz_species_revision` (
    `revision_id` int NOT NULL AUTO_INCREMENT,
    `species_id` int NOT NULL,
    `base_version` int NOT NULL,
    `proposer_id` int NOT NULL,
    `habitat` varchar(500) DEFAULT NULL,
    `morphology` text,
    `description` text,
    `protection` varchar(64) DEFAULT NULL,
    `source` varchar(255) NOT NULL,
    `status` varchar(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / APPROVED / REJECTED',
    `reviewer_id` int DEFAULT NULL,
    `decision_note` varchar(500) DEFAULT NULL,
    `submitted_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `decided_at` datetime DEFAULT NULL,
    PRIMARY KEY (`revision_id`),
    KEY `idx_status` (`status`, `revision_id`),
    KEY `idx_proposer` (`proposer_id`, `revision_id`),
    KEY `idx_species` (`species_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='专家物种档案修订';
