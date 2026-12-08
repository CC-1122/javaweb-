-- =====================================================================
-- 森知平台 数据库结构（由本地 senzhi_platform 实际结构导出）
-- 导出环境：MySQL 8.0.46，字符集 utf8mb4 / utf8mb4_unicode_ci
-- 共 38 张表；可直接在空库上执行
-- =====================================================================

CREATE DATABASE IF NOT EXISTS senzhi_platform
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE senzhi_platform;

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
DROP TABLE IF EXISTS `answer_reference`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `answer_reference` (
  `ref_id` int NOT NULL AUTO_INCREMENT,
  `msg_id` int NOT NULL,
  `ref_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'SPECIES / KNOWLEDGE / ARTICLE',
  `ref_id_value` int NOT NULL,
  `note` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`ref_id`),
  KEY `idx_msg` (`msg_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='回答引用';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `biz_favorite`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `biz_favorite` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `species_id` int NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_species` (`user_id`,`species_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='物种收藏';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `biz_file`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `biz_file` (
  `file_id` int NOT NULL AUTO_INCREMENT,
  `original_name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `stored_path` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `file_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'IMAGE / AUDIO / DOC / OTHER',
  `mime_type` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `file_size` bigint NOT NULL DEFAULT '0',
  `uploader_id` int NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`file_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文件存储';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `biz_file_relation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `biz_file_relation` (
  `id` int NOT NULL AUTO_INCREMENT,
  `file_id` int NOT NULL,
  `target_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `target_id` int NOT NULL,
  `purpose` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '如 COVER / ATTACH / SPECS',
  PRIMARY KEY (`id`),
  KEY `idx_file` (`file_id`),
  KEY `idx_target` (`target_type`,`target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文件关联';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `biz_observation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `biz_observation` (
  `obs_id` int NOT NULL AUTO_INCREMENT,
  `observer_id` int NOT NULL,
  `org_id` int DEFAULT NULL,
  `task_id` int DEFAULT NULL,
  `area_id` int DEFAULT NULL,
  `sub_area_id` int DEFAULT NULL,
  `site_id` int DEFAULT NULL COMMENT '走查点',
  `species_id` int DEFAULT NULL COMMENT '可空(待鉴定)',
  `tentative_name` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '暂定名',
  `obs_date` date NOT NULL,
  `quantity` int DEFAULT NULL,
  `habitat` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `behavior` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `lng` decimal(11,8) DEFAULT NULL COMMENT '实测坐标',
  `lat` decimal(10,8) DEFAULT NULL,
  `loc_source` varchar(16) COLLATE utf8mb4_unicode_ci DEFAULT 'MANUAL' COMMENT 'GPS / MAP / MANUAL / MOCK',
  `loc_precision` decimal(8,2) DEFAULT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `public_scope` varchar(16) COLLATE utf8mb4_unicode_ci DEFAULT 'PRIVATE' COMMENT 'PRIVATE / ORG / PUBLIC',
  `audit_status` tinyint NOT NULL DEFAULT '1',
  `deleted_flag` tinyint NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`obs_id`),
  KEY `idx_observer` (`observer_id`),
  KEY `idx_task` (`task_id`),
  KEY `idx_species` (`species_id`),
  KEY `idx_area` (`area_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='观察记录';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `biz_sample`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `biz_sample` (
  `sample_id` int NOT NULL AUTO_INCREMENT,
  `file_id` int NOT NULL COMMENT '关联文件表',
  `species_id` int DEFAULT NULL COMMENT '可空：未鉴定样本',
  `media_type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'IMAGE / AUDIO',
  `source_obs_id` int DEFAULT NULL COMMENT '来源观察记录',
  `work_area_id` int DEFAULT NULL,
  `collected_at` datetime DEFAULT NULL,
  `org_id` int DEFAULT NULL,
  `creator_id` int NOT NULL,
  `audit_status` tinyint NOT NULL DEFAULT '1',
  `deleted_flag` tinyint NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`sample_id`),
  UNIQUE KEY `file_id` (`file_id`),
  KEY `idx_species` (`species_id`),
  KEY `idx_creator` (`creator_id`),
  KEY `idx_work_area` (`work_area_id`),
  KEY `idx_media` (`media_type`,`deleted_flag`),
  KEY `idx_species_media` (`species_id`,`media_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='物种样本';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `biz_sample_relation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `biz_sample_relation` (
  `id` int NOT NULL AUTO_INCREMENT,
  `sample_id` int NOT NULL,
  `obs_id` int NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sample_obs` (`sample_id`,`obs_id`),
  KEY `idx_obs` (`obs_id`),
  KEY `idx_sample` (`sample_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='样本与观察关联';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `biz_species`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `biz_species` (
  `species_id` int NOT NULL AUTO_INCREMENT,
  `taxon_id` int NOT NULL COMMENT '对应分类叶节点',
  `cn_name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL,
  `latin_name` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `category` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'ANIMAL / PLANT',
  `habitat` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '生境',
  `morphology` text COLLATE utf8mb4_unicode_ci COMMENT '形态特征',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '简介',
  `protection` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '保护等级',
  `source` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '资料来源',
  `cover_url` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `audit_status` tinyint NOT NULL DEFAULT '1' COMMENT '1已通过',
  `maintainer_id` int DEFAULT NULL,
  `catalog_version` int NOT NULL DEFAULT 1 COMMENT '档案编辑版本',
  `deleted_flag` tinyint NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`species_id`),
  UNIQUE KEY `uk_taxon` (`taxon_id`),
  KEY `idx_name` (`cn_name`),
  KEY `idx_category` (`category`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='物种档案';
DROP TABLE IF EXISTS `biz_species_revision`;
CREATE TABLE `biz_species_revision` (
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
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `biz_verification`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `biz_verification` (
  `verify_id` int NOT NULL AUTO_INCREMENT,
  `target_type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'IDENTIFY / OBSERVATION',
  `target_id` int NOT NULL,
  `verifier_id` int NOT NULL COMMENT '专家user_id',
  `conclusion` varchar(24) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'CONFIRM / NEED_MORE / UNCERTAIN',
  `opinion` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`verify_id`),
  KEY `idx_target` (`target_type`,`target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='专家复核';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `chat_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `chat_message` (
  `msg_id` int NOT NULL AUTO_INCREMENT,
  `session_id` int NOT NULL,
  `msg_type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'USER / ASSISTANT',
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `answer_mode` varchar(16) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'MOCK / KB / LLM',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`msg_id`),
  KEY `idx_session` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会话消息';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `chat_session`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `chat_session` (
  `session_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `title` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`session_id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='问答会话';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `community_comment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `community_comment` (
  `comment_id` int NOT NULL AUTO_INCREMENT,
  `post_id` int NOT NULL,
  `user_id` int NOT NULL,
  `content` varchar(1000) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` tinyint NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`comment_id`),
  KEY `idx_post` (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='社区评论';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `community_like`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `community_like` (
  `id` int NOT NULL AUTO_INCREMENT,
  `post_id` int NOT NULL,
  `user_id` int NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_user` (`post_id`,`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='点赞';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `community_post`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `community_post` (
  `post_id` int NOT NULL AUTO_INCREMENT,
  `author_id` int NOT NULL,
  `category` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'NOTE / SCIENCE / IDENTIFY_REQUEST',
  `title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `image_file_id` int DEFAULT NULL COMMENT '观察照片，对应 biz_file.file_id',
  `obs_id` int DEFAULT NULL COMMENT '关联观察',
  `status` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT / PENDING / PUBLISHED / REJECTED / OFFLINE',
  `audit_comment` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `published_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`post_id`),
  KEY `idx_author` (`author_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='社区帖子';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `community_report`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `community_report` (
  `report_id` int NOT NULL AUTO_INCREMENT,
  `target_type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'POST / COMMENT',
  `target_id` int NOT NULL,
  `reporter_id` int NOT NULL,
  `reason` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0处理中 1已处理',
  `handler_id` int DEFAULT NULL,
  `handle_result` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `handled_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`report_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内容举报';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `expert_profile`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `expert_profile` (
  `expert_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `field_direction` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '如 植物分类 / 鸟类声学',
  `bio` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `cert_file_id` int DEFAULT NULL COMMENT '证明材料文件ID',
  `audit_status` tinyint NOT NULL DEFAULT '0' COMMENT '0待审核 1通过 2驳回',
  `audit_comment` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `auditor_id` int DEFAULT NULL,
  `audited_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`expert_id`),
  UNIQUE KEY `user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='专家认证资料';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `expert_question`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `expert_question` (
  `q_id` int NOT NULL AUTO_INCREMENT,
  `question_no` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `asker_id` int NOT NULL,
  `expert_id` int DEFAULT NULL,
  `title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `background` text COLLATE utf8mb4_unicode_ci,
  `status` varchar(24) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING_ASSIGN' COMMENT 'PENDING_ASSIGN / TO_ACCEPT / PROCESSING / NEED_SUPPLY / ANSWERED / CLOSED',
  `is_public` tinyint NOT NULL DEFAULT '0',
  `assigned_at` datetime DEFAULT NULL,
  `closed_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`q_id`),
  UNIQUE KEY `question_no` (`question_no`),
  KEY `idx_asker` (`asker_id`),
  KEY `idx_expert` (`expert_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='专家问题';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `expert_reply`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `expert_reply` (
  `reply_id` int NOT NULL AUTO_INCREMENT,
  `q_id` int NOT NULL,
  `author_id` int NOT NULL,
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`reply_id`),
  KEY `idx_q` (`q_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='专家答复';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `field_drone_flight`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `field_drone_flight` (
  `flight_id` int NOT NULL AUTO_INCREMENT,
  `task_id` int NOT NULL,
  `flight_no` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `operator_id` int NOT NULL,
  `started_at` datetime DEFAULT NULL,
  `ended_at` datetime DEFAULT NULL,
  `note` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `anomaly` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`flight_id`),
  KEY `idx_task` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='无人机架次记录';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `field_project`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `field_project` (
  `project_id` int NOT NULL AUTO_INCREMENT,
  `org_id` int NOT NULL,
  `name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL,
  `leader_id` int DEFAULT NULL,
  `description` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `start_date` date DEFAULT NULL,
  `end_date` date DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`project_id`),
  KEY `idx_org` (`org_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='调查项目';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `field_sub_area`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `field_sub_area` (
  `sub_area_id` int NOT NULL AUTO_INCREMENT,
  `area_id` int NOT NULL,
  `name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL,
  `boundary_json` json NOT NULL,
  `version_no` int NOT NULL DEFAULT '1',
  `status` tinyint NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`sub_area_id`),
  KEY `idx_area` (`area_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='作业区分区';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `field_survey_site`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `field_survey_site` (
  `site_id` int NOT NULL AUTO_INCREMENT,
  `task_id` int NOT NULL,
  `parent_id` int DEFAULT NULL COMMENT '样线ID(样点的父)',
  `name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL,
  `site_type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'TRANSECT_LINE / SAMPLE_POINT / TAKEOFF',
  `lng` decimal(11,8) DEFAULT NULL,
  `lat` decimal(10,8) DEFAULT NULL,
  `radius_m` int DEFAULT '30' COMMENT '到达半径',
  `min_photo` int NOT NULL DEFAULT '1',
  `required` tinyint NOT NULL DEFAULT '1' COMMENT '是否必到',
  `survey_order` int NOT NULL DEFAULT '0',
  `note` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`site_id`),
  KEY `idx_task` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='样线与样点';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `field_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `field_task` (
  `task_id` int NOT NULL AUTO_INCREMENT,
  `project_id` int NOT NULL,
  `area_id` int NOT NULL,
  `sub_area_id` int DEFAULT NULL,
  `task_no` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL,
  `exec_method` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'GROUND / DRONE',
  `target_id` int DEFAULT NULL COMMENT '目标物种ID或NULL=待鉴定',
  `survey_goal` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `priority` tinyint NOT NULL DEFAULT '2' COMMENT '1高 2中 3低',
  `start_time` datetime DEFAULT NULL,
  `end_time` datetime DEFAULT NULL,
  `leader_id` int DEFAULT NULL,
  `executor_id` int DEFAULT NULL,
  `scope_type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'FULL_AREA' COMMENT 'FULL_AREA / SUB_AREA / CUSTOM',
  `scope_json` json DEFAULT NULL COMMENT '自定义边界',
  `plan_version` int NOT NULL DEFAULT '1',
  `material_req` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(24) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/TO_ACCEPT/TO_START/IN_PROGRESS/TO_ACCEPTANCE/NEED_FIX/COMPLETED/CANCELLED',
  `cancel_reason` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `deleted_flag` tinyint NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`task_id`),
  UNIQUE KEY `task_no` (`task_no`),
  KEY `idx_project` (`project_id`),
  KEY `idx_area` (`area_id`),
  KEY `idx_executor` (`executor_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='野外调查任务';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `field_work_area`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `field_work_area` (
  `area_id` int NOT NULL AUTO_INCREMENT,
  `org_id` int NOT NULL,
  `name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL,
  `type` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `habitat` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '生境类型',
  `admin_div` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '行政区划',
  `center_lng` decimal(11,8) DEFAULT NULL,
  `center_lat` decimal(10,8) DEFAULT NULL,
  `boundary_type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'POLYGON' COMMENT 'POLYGON / CIRCLE / RECT',
  `boundary_json` json DEFAULT NULL COMMENT '顶点数组或圆心+半径',
  `version_no` int NOT NULL DEFAULT '1',
  `status` tinyint NOT NULL DEFAULT '1',
  `creator_id` int NOT NULL,
  `deleted_flag` tinyint NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`area_id`),
  KEY `idx_org` (`org_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='作业区';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `identify_result`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `identify_result` (
  `result_id` int NOT NULL AUTO_INCREMENT,
  `task_id` int NOT NULL,
  `species_id` int DEFAULT NULL,
  `individual_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '个体编号/计数结果',
  `score` decimal(5,4) DEFAULT NULL,
  `rank_num` int NOT NULL DEFAULT '1',
  `annot_json` json DEFAULT NULL COMMENT '计数目标框坐标等',
  `source` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MOCK',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `review_status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'NOT_REQUESTED' COMMENT 'NOT_REQUESTED / PENDING / COMPLETED',
  `review_background` text COLLATE utf8mb4_unicode_ci COMMENT '用户提交的复核背景',
  `review_requested_at` datetime DEFAULT NULL,
  PRIMARY KEY (`result_id`),
  KEY `idx_task` (`task_id`),
  KEY `idx_species` (`species_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='识别结果';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `identify_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `identify_task` (
  `task_id` int NOT NULL AUTO_INCREMENT,
  `submitter_id` int NOT NULL,
  `media_type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'IMAGE / AUDIO',
  `sub_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'PLANT / ANIMAL / INDIVIDUAL / DRONE_COUNT / BIRD_VOICE',
  `file_id` int NOT NULL,
  `invoke_mode` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MOCK' COMMENT 'MOCK / API',
  `status` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/SUCCESS/FAILED',
  `started_at` datetime DEFAULT NULL,
  `finished_at` datetime DEFAULT NULL,
  `error_msg` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`task_id`),
  KEY `idx_submitter` (`submitter_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='识别任务';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `knowledge_entity`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `knowledge_entity` (
  `entity_id` int NOT NULL AUTO_INCREMENT,
  `entity_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'HABITAT/FOOD/BEHAVIOR/...',
  `name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `source` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`entity_id`),
  UNIQUE KEY `uk_type_name` (`entity_type`,`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识实体';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `knowledge_relation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `knowledge_relation` (
  `relation_id` int NOT NULL AUTO_INCREMENT,
  `subject_id` int NOT NULL,
  `subject_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'SPECIES / ENTITY',
  `relation_type` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '如 HABITAT_IN / EATS / OBSERVED_IN',
  `object_id` int NOT NULL,
  `object_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `source` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `audit_status` tinyint NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`relation_id`),
  KEY `idx_subject` (`subject_id`,`subject_type`),
  KEY `idx_object` (`object_id`,`object_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识关系三元组';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `org_member`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `org_member` (
  `id` int NOT NULL AUTO_INCREMENT,
  `org_id` int NOT NULL,
  `user_id` int NOT NULL,
  `duty` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '职责: 管理者/作业人员',
  `status` tinyint NOT NULL DEFAULT '1',
  `joined_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_org_user` (`org_id`,`user_id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='单位成员';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `org_organization`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `org_organization` (
  `org_id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `contact_name` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `contact_phone` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `deleted_flag` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`org_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='单位';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_biz_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_biz_history` (
  `history_id` bigint NOT NULL AUTO_INCREMENT,
  `target_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `target_id` int NOT NULL,
  `old_status` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `new_status` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `operator_id` int DEFAULT NULL,
  `identity_id` int DEFAULT NULL,
  `reason` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`history_id`),
  KEY `idx_target` (`target_type`,`target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='业务状态变更历史';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_notification`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_notification` (
  `notif_id` int NOT NULL AUTO_INCREMENT,
  `receiver_id` int NOT NULL,
  `target_type` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `target_id` int DEFAULT NULL,
  `content` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `is_read` tinyint NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`notif_id`),
  KEY `idx_receiver` (`receiver_id`,`is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统通知';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_operation_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_operation_log` (
  `log_id` bigint NOT NULL AUTO_INCREMENT,
  `operator_id` int DEFAULT NULL,
  `identity_id` int DEFAULT NULL COMMENT '实际执行身份ID(区别于登录账号)',
  `operation` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `target_type` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `target_id` int DEFAULT NULL,
  `detail` varchar(2000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `result` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'SUCCESS',
  `fail_reason` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`log_id`),
  KEY `idx_op` (`operator_id`),
  KEY `idx_time` (`created_at`),
  KEY `idx_target` (`target_type`,`target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role` (
  `role_id` int NOT NULL AUTO_INCREMENT,
  `role_code` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'SUPER_ADMIN / ADMIN / EXPERT / WORKER / MGR / USER',
  `role_name` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `is_super` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否超级管理员角色',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`role_id`),
  UNIQUE KEY `role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统角色';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user` (
  `user_id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password_hash` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'BCrypt 或 MD5+盐',
  `salt` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `real_name` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `phone` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `avatar_url` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `bio` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '1启用 0禁用',
  `last_login_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user_role` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `role_id` int NOT NULL,
  `assigned_by` int DEFAULT NULL COMMENT '授权人user_id',
  `assigned_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`),
  KEY `idx_role` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户-角色关联';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `taxon_node`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `taxon_node` (
  `taxon_id` int NOT NULL AUTO_INCREMENT,
  `parent_id` int DEFAULT NULL,
  `cn_name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL,
  `latin_name` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `rank` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'KINGDOM/PHYLUM/CLASS/ORDER/FAMILY/GENUS/SPECIES',
  `category` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'ANIMAL / PLANT',
  `source` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '分类体系来源',
  `sort_order` int NOT NULL DEFAULT '0',
  `has_species` tinyint NOT NULL DEFAULT '0' COMMENT '是否为物种叶节点',
  PRIMARY KEY (`taxon_id`),
  KEY `idx_parent` (`parent_id`),
  KEY `idx_rank` (`rank`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='生物分类节点';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

