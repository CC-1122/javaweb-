-- =====================================================================
-- 森知平台 演示数据（由本地 senzhi_platform 实际数据导出）
-- 适用：先执行 schema.sql，再执行本脚本；只在空库执行
-- 说明：全部使用显式主键，便于与后续 09 样本数据对齐
-- =====================================================================

USE senzhi_platform;
SET NAMES utf8mb4;

-- ---------- sys_role ----------
INSERT INTO `sys_role` (`role_id`, `role_code`, `role_name`, `description`, `is_super`, `created_at`) VALUES (1,'SUPER_ADMIN','超级管理员','全系统权限',1,'2026-12-01 21:39:32');
INSERT INTO `sys_role` (`role_id`, `role_code`, `role_name`, `description`, `is_super`, `created_at`) VALUES (2,'ADMIN','系统管理员','账号/单位/内容审核',0,'2026-12-01 21:39:32');
INSERT INTO `sys_role` (`role_id`, `role_code`, `role_name`, `description`, `is_super`, `created_at`) VALUES (3,'EXPERT','专家','复核/问答/物种共建',0,'2026-12-01 21:39:32');
INSERT INTO `sys_role` (`role_id`, `role_code`, `role_name`, `description`, `is_super`, `created_at`) VALUES (4,'WORKER','作业人员','野外采集/观察提交',0,'2026-12-01 21:39:32');
INSERT INTO `sys_role` (`role_id`, `role_code`, `role_name`, `description`, `is_super`, `created_at`) VALUES (5,'ORG_MGR','单位管理者','本单位成员/项目/任务',0,'2026-12-01 21:39:32');
INSERT INTO `sys_role` (`role_id`, `role_code`, `role_name`, `description`, `is_super`, `created_at`) VALUES (6,'USER','注册用户','识图/知音/社区/收藏',0,'2026-12-01 21:39:32');

-- ---------- sys_user ----------
INSERT INTO `sys_user` (`user_id`, `username`, `password_hash`, `salt`, `real_name`, `email`, `phone`, `avatar_url`, `bio`, `status`, `last_login_at`, `created_at`, `updated_at`) VALUES (1,'superadmin','$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a',NULL,'超级管理员','super@senzhi.edu',NULL,NULL,NULL,1,NULL,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `sys_user` (`user_id`, `username`, `password_hash`, `salt`, `real_name`, `email`, `phone`, `avatar_url`, `bio`, `status`, `last_login_at`, `created_at`, `updated_at`) VALUES (2,'admin','$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a',NULL,'王管理','admin@senzhi.edu',NULL,NULL,NULL,1,NULL,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `sys_user` (`user_id`, `username`, `password_hash`, `salt`, `real_name`, `email`, `phone`, `avatar_url`, `bio`, `status`, `last_login_at`, `created_at`, `updated_at`) VALUES (3,'expert1','$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a',NULL,'李专家','expert1@senzhi.edu',NULL,NULL,NULL,1,NULL,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `sys_user` (`user_id`, `username`, `password_hash`, `salt`, `real_name`, `email`, `phone`, `avatar_url`, `bio`, `status`, `last_login_at`, `created_at`, `updated_at`) VALUES (4,'expert2','$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a',NULL,'张鸟类','expert2@senzhi.edu',NULL,NULL,NULL,1,NULL,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `sys_user` (`user_id`, `username`, `password_hash`, `salt`, `real_name`, `email`, `phone`, `avatar_url`, `bio`, `status`, `last_login_at`, `created_at`, `updated_at`) VALUES (5,'orgmgr_a','$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a',NULL,'A单位长','mgr_a@senzhi.edu',NULL,NULL,NULL,1,NULL,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `sys_user` (`user_id`, `username`, `password_hash`, `salt`, `real_name`, `email`, `phone`, `avatar_url`, `bio`, `status`, `last_login_at`, `created_at`, `updated_at`) VALUES (6,'worker_a1','$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a',NULL,'作业小A1','w_a1@senzhi.edu',NULL,NULL,NULL,1,NULL,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `sys_user` (`user_id`, `username`, `password_hash`, `salt`, `real_name`, `email`, `phone`, `avatar_url`, `bio`, `status`, `last_login_at`, `created_at`, `updated_at`) VALUES (7,'worker_a2','$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a',NULL,'作业小A2','w_a2@senzhi.edu',NULL,NULL,NULL,1,NULL,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `sys_user` (`user_id`, `username`, `password_hash`, `salt`, `real_name`, `email`, `phone`, `avatar_url`, `bio`, `status`, `last_login_at`, `created_at`, `updated_at`) VALUES (8,'orgmgr_b','$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a',NULL,'B单位长','mgr_b@senzhi.edu',NULL,NULL,NULL,1,NULL,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `sys_user` (`user_id`, `username`, `password_hash`, `salt`, `real_name`, `email`, `phone`, `avatar_url`, `bio`, `status`, `last_login_at`, `created_at`, `updated_at`) VALUES (9,'worker_b1','$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a',NULL,'作业小B1','w_b1@senzhi.edu',NULL,NULL,NULL,1,NULL,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `sys_user` (`user_id`, `username`, `password_hash`, `salt`, `real_name`, `email`, `phone`, `avatar_url`, `bio`, `status`, `last_login_at`, `created_at`, `updated_at`) VALUES (10,'user1','$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a',NULL,'游客小明','user1@senzhi.edu',NULL,NULL,NULL,1,NULL,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `sys_user` (`user_id`, `username`, `password_hash`, `salt`, `real_name`, `email`, `phone`, `avatar_url`, `bio`, `status`, `last_login_at`, `created_at`, `updated_at`) VALUES (11,'user2','$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a',NULL,'观鸟小红','user2@senzhi.edu',NULL,NULL,NULL,1,NULL,'2026-12-01 21:39:32','2026-12-01 21:39:32');

-- ---------- sys_user_role ----------
INSERT INTO `sys_user_role` (`id`, `user_id`, `role_id`, `assigned_by`, `assigned_at`) VALUES (1,1,1,1,'2026-12-01 21:39:32');
INSERT INTO `sys_user_role` (`id`, `user_id`, `role_id`, `assigned_by`, `assigned_at`) VALUES (2,2,2,1,'2026-12-01 21:39:32');
INSERT INTO `sys_user_role` (`id`, `user_id`, `role_id`, `assigned_by`, `assigned_at`) VALUES (3,3,3,1,'2026-12-01 21:39:32');
INSERT INTO `sys_user_role` (`id`, `user_id`, `role_id`, `assigned_by`, `assigned_at`) VALUES (4,3,2,1,'2026-12-01 21:39:32');
INSERT INTO `sys_user_role` (`id`, `user_id`, `role_id`, `assigned_by`, `assigned_at`) VALUES (5,4,3,1,'2026-12-01 21:39:32');
INSERT INTO `sys_user_role` (`id`, `user_id`, `role_id`, `assigned_by`, `assigned_at`) VALUES (6,5,5,1,'2026-12-01 21:39:32');
INSERT INTO `sys_user_role` (`id`, `user_id`, `role_id`, `assigned_by`, `assigned_at`) VALUES (7,6,4,5,'2026-12-01 21:39:32');
INSERT INTO `sys_user_role` (`id`, `user_id`, `role_id`, `assigned_by`, `assigned_at`) VALUES (8,7,4,5,'2026-12-01 21:39:32');
INSERT INTO `sys_user_role` (`id`, `user_id`, `role_id`, `assigned_by`, `assigned_at`) VALUES (9,8,5,1,'2026-12-01 21:39:32');
INSERT INTO `sys_user_role` (`id`, `user_id`, `role_id`, `assigned_by`, `assigned_at`) VALUES (10,9,4,8,'2026-12-01 21:39:32');
INSERT INTO `sys_user_role` (`id`, `user_id`, `role_id`, `assigned_by`, `assigned_at`) VALUES (11,10,6,1,'2026-12-01 21:39:32');
INSERT INTO `sys_user_role` (`id`, `user_id`, `role_id`, `assigned_by`, `assigned_at`) VALUES (12,11,6,1,'2026-12-01 21:39:32');

-- ---------- org_organization ----------
INSERT INTO `org_organization` (`org_id`, `name`, `description`, `contact_name`, `contact_phone`, `status`, `created_at`, `deleted_flag`) VALUES (1,'北京林业大学学生调查队','教学实习单位',NULL,NULL,1,'2026-12-01 21:39:32',0);
INSERT INTO `org_organization` (`org_id`, `name`, `description`, `contact_name`, `contact_phone`, `status`, `created_at`, `deleted_flag`) VALUES (2,'北京野生动物保护协会','社会调查单位',NULL,NULL,1,'2026-12-01 21:39:32',0);

-- ---------- org_member ----------
INSERT INTO `org_member` (`id`, `org_id`, `user_id`, `duty`, `status`, `joined_at`) VALUES (1,1,5,'单位管理者',1,'2026-12-01 21:39:32');
INSERT INTO `org_member` (`id`, `org_id`, `user_id`, `duty`, `status`, `joined_at`) VALUES (2,1,6,'作业人员',1,'2026-12-01 21:39:32');
INSERT INTO `org_member` (`id`, `org_id`, `user_id`, `duty`, `status`, `joined_at`) VALUES (3,1,7,'作业人员',1,'2026-12-01 21:39:32');
INSERT INTO `org_member` (`id`, `org_id`, `user_id`, `duty`, `status`, `joined_at`) VALUES (4,2,8,'单位管理者',1,'2026-12-01 21:39:32');
INSERT INTO `org_member` (`id`, `org_id`, `user_id`, `duty`, `status`, `joined_at`) VALUES (5,2,9,'作业人员',1,'2026-12-01 21:39:32');
INSERT INTO `org_member` (`id`, `org_id`, `user_id`, `duty`, `status`, `joined_at`) VALUES (6,1,10,'观察员',1,'2026-12-01 21:39:32');
INSERT INTO `org_member` (`id`, `org_id`, `user_id`, `duty`, `status`, `joined_at`) VALUES (7,1,11,'观察员',1,'2026-12-01 21:39:32');

-- ---------- expert_profile ----------
INSERT INTO `expert_profile` (`expert_id`, `user_id`, `field_direction`, `bio`, `cert_file_id`, `audit_status`, `audit_comment`, `auditor_id`, `audited_at`, `created_at`) VALUES (1,3,'植物分类与植物生态','植物学硕士，擅长华北地区被子植物分类',NULL,1,NULL,NULL,NULL,'2026-12-01 21:39:32');
INSERT INTO `expert_profile` (`expert_id`, `user_id`, `field_direction`, `bio`, `cert_file_id`, `audit_status`, `audit_comment`, `auditor_id`, `audited_at`, `created_at`) VALUES (2,4,'鸟类声学与行为学','鸟类声学博士，北京观鸟会顾问',NULL,1,NULL,NULL,NULL,'2026-12-01 21:39:32');

-- ---------- taxon_node ----------
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (1,NULL,'动物界','Animalia','KINGDOM','ANIMAL',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (2,1,'脊椎动物门','Chordata','PHYLUM','ANIMAL',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (3,2,'鸟纲','Aves','CLASS','ANIMAL',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (4,2,'哺乳纲','Mammalia','CLASS','ANIMAL',NULL,2,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (5,3,'雀形目','Passeriformes','ORDER','ANIMAL',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (6,3,'隼形目','Falconiformes','ORDER','ANIMAL',NULL,2,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (7,5,'鸦科','Corvidae','FAMILY','ANIMAL',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (8,5,'麻雀科','Passeridae','FAMILY','ANIMAL',NULL,2,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (9,7,'鸦属','Corvus','GENUS','ANIMAL',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (10,8,'麻雀属','Passer','GENUS','ANIMAL',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (11,9,'喜鹊','Pica pica','SPECIES','ANIMAL',NULL,1,1);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (12,10,'树麻雀','Passer montanus','SPECIES','ANIMAL',NULL,1,1);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (13,6,'金雕','Aquila chrysaetos','SPECIES','ANIMAL',NULL,1,1);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (14,NULL,'植物界','Plantae','KINGDOM','PLANT',NULL,2,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (15,14,'被子植物门','Angiosperms','PHYLUM','PLANT',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (16,15,'双子叶纲','Magnoliopsida','CLASS','PLANT',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (17,16,'壳斗目','Fagales','ORDER','PLANT',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (18,17,'壳斗科','Fagaceae','FAMILY','PLANT',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (19,18,'栎属','Quercus','GENUS','PLANT',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (20,19,'蒙古栎','Quercus mongolica','SPECIES','PLANT',NULL,1,1);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (21,16,'桑科','Moraceae','FAMILY','PLANT',NULL,2,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (22,21,'榕属','Ficus','GENUS','PLANT',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (23,22,'构树','Broussonetia papyrifera','SPECIES','PLANT',NULL,1,1);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (24,15,'银杏纲','Ginkgoopsida','CLASS','PLANT',NULL,2,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (25,24,'银杏目','Ginkgoales','ORDER','PLANT',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (26,25,'银杏科','Ginkgoaceae','FAMILY','PLANT',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (27,26,'银杏属','Ginkgo','GENUS','PLANT',NULL,1,0);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (28,27,'银杏','Ginkgo biloba','SPECIES','PLANT',NULL,1,1);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (29,7,'灰喜鹊','Cyanopica cyanus','SPECIES','ANIMAL',NULL,3,1);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (30,5,'白头鹎','Pycnonotus sinensis','SPECIES','ANIMAL',NULL,3,1);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (31,3,'珠颈斑鸠','Spilopelia chinensis','SPECIES','ANIMAL',NULL,3,1);
INSERT INTO `taxon_node` (`taxon_id`, `parent_id`, `cn_name`, `latin_name`, `rank`, `category`, `source`, `sort_order`, `has_species`) VALUES (32,3,'绿头鸭','Anas platyrhynchos','SPECIES','ANIMAL',NULL,3,1);

-- ---------- biz_species ----------
INSERT INTO `biz_species` (`species_id`, `taxon_id`, `cn_name`, `latin_name`, `category`, `habitat`, `morphology`, `description`, `protection`, `source`, `cover_url`, `audit_status`, `maintainer_id`, `deleted_flag`, `created_at`, `updated_at`) VALUES (1,11,'喜鹊','Pica pica','ANIMAL','城市公园、农田','头黑肩白尾长','常见鸦科鸟类，适应性强','无危','中国鸟类志',NULL,1,3,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `biz_species` (`species_id`, `taxon_id`, `cn_name`, `latin_name`, `category`, `habitat`, `morphology`, `description`, `protection`, `source`, `cover_url`, `audit_status`, `maintainer_id`, `deleted_flag`, `created_at`, `updated_at`) VALUES (2,12,'树麻雀','Passer montanus','ANIMAL','人类聚居区','体型小，褐灰色','最常见的城市鸟类','无危','中国鸟类志',NULL,1,3,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `biz_species` (`species_id`, `taxon_id`, `cn_name`, `latin_name`, `category`, `habitat`, `morphology`, `description`, `protection`, `source`, `cover_url`, `audit_status`, `maintainer_id`, `deleted_flag`, `created_at`, `updated_at`) VALUES (3,13,'金雕','Aquila chrysaetos','ANIMAL','山地草原','大型猛禽，暗褐色','国家一级保护动物','一级保护','IUCN红色名录',NULL,1,4,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `biz_species` (`species_id`, `taxon_id`, `cn_name`, `latin_name`, `category`, `habitat`, `morphology`, `description`, `protection`, `source`, `cover_url`, `audit_status`, `maintainer_id`, `deleted_flag`, `created_at`, `updated_at`) VALUES (4,20,'蒙古栎','Quercus mongolica','PLANT','山地森林','落叶乔木，叶倒卵形','华北主要阔叶树种','无危','中国植物志',NULL,1,3,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `biz_species` (`species_id`, `taxon_id`, `cn_name`, `latin_name`, `category`, `habitat`, `morphology`, `description`, `protection`, `source`, `cover_url`, `audit_status`, `maintainer_id`, `deleted_flag`, `created_at`, `updated_at`) VALUES (5,23,'构树','Broussonetia papyrifera','PLANT','路旁沟边','树皮灰白色，叶常裂','适应性强的常见树种','无危','中国植物志',NULL,1,3,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `biz_species` (`species_id`, `taxon_id`, `cn_name`, `latin_name`, `category`, `habitat`, `morphology`, `description`, `protection`, `source`, `cover_url`, `audit_status`, `maintainer_id`, `deleted_flag`, `created_at`, `updated_at`) VALUES (6,28,'银杏','Ginkgo biloba','PLANT','栽培/野生','银杏叶扇形独特','活化石，孑遗植物','濒危','IUCN红色名录',NULL,1,3,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `biz_species` (`species_id`, `taxon_id`, `cn_name`, `latin_name`, `category`, `habitat`, `morphology`, `description`, `protection`, `source`, `cover_url`, `audit_status`, `maintainer_id`, `deleted_flag`, `created_at`, `updated_at`) VALUES (7,29,'灰喜鹊','Cyanopica cyanus','ANIMAL','城市公园、林地','蓝灰色，长尾','常见鸦科鸟类，集群活动','无危','中国鸟类志',NULL,1,3,0,'2026-12-02 14:42:39','2026-12-02 14:42:39');
INSERT INTO `biz_species` (`species_id`, `taxon_id`, `cn_name`, `latin_name`, `category`, `habitat`, `morphology`, `description`, `protection`, `source`, `cover_url`, `audit_status`, `maintainer_id`, `deleted_flag`, `created_at`, `updated_at`) VALUES (8,30,'白头鹎','Pycnonotus sinensis','ANIMAL','灌丛、公园','头顶黑，枕部白','常见城市鸣禽','无危','中国鸟类志',NULL,1,3,0,'2026-12-02 14:42:39','2026-12-02 14:42:39');
INSERT INTO `biz_species` (`species_id`, `taxon_id`, `cn_name`, `latin_name`, `category`, `habitat`, `morphology`, `description`, `protection`, `source`, `cover_url`, `audit_status`, `maintainer_id`, `deleted_flag`, `created_at`, `updated_at`) VALUES (9,31,'珠颈斑鸠','Spilopelia chinensis','ANIMAL','农田、公园','颈侧黑底白点','常见鸠鸽科鸟类','无危','中国鸟类志',NULL,1,4,0,'2026-12-02 14:42:39','2026-12-02 14:42:39');
INSERT INTO `biz_species` (`species_id`, `taxon_id`, `cn_name`, `latin_name`, `category`, `habitat`, `morphology`, `description`, `protection`, `source`, `cover_url`, `audit_status`, `maintainer_id`, `deleted_flag`, `created_at`, `updated_at`) VALUES (10,32,'绿头鸭','Anas platyrhynchos','ANIMAL','湖泊、河流','雄鸟头绿色','常见水鸟，家鸭祖先','无危','中国鸟类志',NULL,1,4,0,'2026-12-02 14:42:39','2026-12-02 14:42:39');

-- ---------- knowledge_entity ----------
INSERT INTO `knowledge_entity` (`entity_id`, `entity_type`, `name`, `description`, `source`) VALUES (1,'HABITAT','城市公园','人工绿化区域','分类整理');
INSERT INTO `knowledge_entity` (`entity_id`, `entity_type`, `name`, `description`, `source`) VALUES (2,'HABITAT','山地森林','海拔500-2000m林区','分类整理');
INSERT INTO `knowledge_entity` (`entity_id`, `entity_type`, `name`, `description`, `source`) VALUES (3,'HABITAT','人类聚居区','居民区、农田','分类整理');
INSERT INTO `knowledge_entity` (`entity_id`, `entity_type`, `name`, `description`, `source`) VALUES (4,'BEHAVIOR','食性杂食','既吃植物也吃动物','分类整理');
INSERT INTO `knowledge_entity` (`entity_id`, `entity_type`, `name`, `description`, `source`) VALUES (5,'FOOD','植物种子','主要食物之一','分类整理');

-- ---------- knowledge_relation ----------
INSERT INTO `knowledge_relation` (`relation_id`, `subject_id`, `subject_type`, `relation_type`, `object_id`, `object_type`, `source`, `audit_status`, `created_at`) VALUES (1,1,'SPECIES','HABITAT_IN',1,'ENTITY','分类整理',1,'2026-12-01 21:39:32');
INSERT INTO `knowledge_relation` (`relation_id`, `subject_id`, `subject_type`, `relation_type`, `object_id`, `object_type`, `source`, `audit_status`, `created_at`) VALUES (2,1,'SPECIES','EATS',5,'ENTITY','分类整理',1,'2026-12-01 21:39:32');
INSERT INTO `knowledge_relation` (`relation_id`, `subject_id`, `subject_type`, `relation_type`, `object_id`, `object_type`, `source`, `audit_status`, `created_at`) VALUES (3,2,'SPECIES','HABITAT_IN',3,'ENTITY','分类整理',1,'2026-12-01 21:39:32');
INSERT INTO `knowledge_relation` (`relation_id`, `subject_id`, `subject_type`, `relation_type`, `object_id`, `object_type`, `source`, `audit_status`, `created_at`) VALUES (4,3,'SPECIES','HABITAT_IN',2,'ENTITY','分类整理',1,'2026-12-01 21:39:32');
INSERT INTO `knowledge_relation` (`relation_id`, `subject_id`, `subject_type`, `relation_type`, `object_id`, `object_type`, `source`, `audit_status`, `created_at`) VALUES (5,4,'SPECIES','HABITAT_IN',2,'ENTITY','分类整理',1,'2026-12-01 21:39:32');
INSERT INTO `knowledge_relation` (`relation_id`, `subject_id`, `subject_type`, `relation_type`, `object_id`, `object_type`, `source`, `audit_status`, `created_at`) VALUES (6,1,'SPECIES','BEHAVIOR',4,'ENTITY','分类整理',1,'2026-12-01 21:39:32');

-- ---------- biz_file (无数据) ----------
-- ---------- field_work_area ----------
INSERT INTO `field_work_area` (`area_id`, `org_id`, `name`, `type`, `habitat`, `admin_div`, `center_lng`, `center_lat`, `boundary_type`, `boundary_json`, `version_no`, `status`, `creator_id`, `deleted_flag`, `created_at`, `updated_at`) VALUES (1,1,'北京林业大学校园西校区','教学测区','人工林','北京市海淀区学院路',116.34560000,40.01230000,'POLYGON','{\"coordinates\": [[116.342, 40.01], [116.35, 40.01], [116.35, 40.015], [116.342, 40.015], [116.342, 40.01]]}',1,1,5,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `field_work_area` (`area_id`, `org_id`, `name`, `type`, `habitat`, `admin_div`, `center_lng`, `center_lat`, `boundary_type`, `boundary_json`, `version_no`, `status`, `creator_id`, `deleted_flag`, `created_at`, `updated_at`) VALUES (2,1,'百望山南坡固定样地','教学测区','山地森林','北京市海淀区百望山',116.26500000,40.04300000,'POLYGON','{\"coordinates\": [[116.26, 40.04], [116.27, 40.04], [116.27, 40.046], [116.26, 40.046], [116.26, 40.04]]}',1,1,5,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `field_work_area` (`area_id`, `org_id`, `name`, `type`, `habitat`, `admin_div`, `center_lng`, `center_lat`, `boundary_type`, `boundary_json`, `version_no`, `status`, `creator_id`, `deleted_flag`, `created_at`, `updated_at`) VALUES (3,2,'野鸭湖湿地保护区A区','野外测区','湿地','北京市延庆区野鸭湖',115.87650000,40.41000000,'POLYGON','{\"coordinates\": [[115.87, 40.405], [115.883, 40.405], [115.883, 40.415], [115.87, 40.415], [115.87, 40.405]]}',1,1,8,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');

-- ---------- field_project ----------
INSERT INTO `field_project` (`project_id`, `org_id`, `name`, `leader_id`, `description`, `start_date`, `end_date`, `status`, `created_at`) VALUES (1,1,'秋季校园植物多样性调查',5,'西校区秋季维管束植物普查','2025-10-01','2025-12-15',1,'2026-12-01 21:39:32');
INSERT INTO `field_project` (`project_id`, `org_id`, `name`, `leader_id`, `description`, `start_date`, `end_date`, `status`, `created_at`) VALUES (2,1,'百望山鸟类季相监测',5,'百望山南坡鸟类迁徙监测','2025-10-01','2025-12-15',1,'2026-12-01 21:39:32');
INSERT INTO `field_project` (`project_id`, `org_id`, `name`, `leader_id`, `description`, `start_date`, `end_date`, `status`, `created_at`) VALUES (3,2,'野鸭湖越冬水鸟同步调查',8,'湿地越冬水鸟计数调查','2025-11-01','2025-12-20',1,'2026-12-01 21:39:32');

-- ---------- field_survey_site ----------
INSERT INTO `field_survey_site` (`site_id`, `task_id`, `parent_id`, `name`, `site_type`, `lng`, `lat`, `radius_m`, `min_photo`, `required`, `survey_order`, `note`) VALUES (1,1,NULL,'走查线1','TRANSECT_LINE',NULL,NULL,0,0,1,1,NULL);
INSERT INTO `field_survey_site` (`site_id`, `task_id`, `parent_id`, `name`, `site_type`, `lng`, `lat`, `radius_m`, `min_photo`, `required`, `survey_order`, `note`) VALUES (2,1,1,'A01-东门入口','SAMPLE_POINT',116.34300000,40.01100000,50,3,1,1,NULL);
INSERT INTO `field_survey_site` (`site_id`, `task_id`, `parent_id`, `name`, `site_type`, `lng`, `lat`, `radius_m`, `min_photo`, `required`, `survey_order`, `note`) VALUES (3,1,1,'A02-教学楼主广场','SAMPLE_POINT',116.34650000,40.01200000,50,3,1,2,NULL);
INSERT INTO `field_survey_site` (`site_id`, `task_id`, `parent_id`, `name`, `site_type`, `lng`, `lat`, `radius_m`, `min_photo`, `required`, `survey_order`, `note`) VALUES (4,1,1,'A03-校园西南小树林','SAMPLE_POINT',116.34250000,40.01350000,80,5,1,3,NULL);
INSERT INTO `field_survey_site` (`site_id`, `task_id`, `parent_id`, `name`, `site_type`, `lng`, `lat`, `radius_m`, `min_photo`, `required`, `survey_order`, `note`) VALUES (5,2,NULL,'走查线1','TRANSECT_LINE',NULL,NULL,0,0,1,1,NULL);
INSERT INTO `field_survey_site` (`site_id`, `task_id`, `parent_id`, `name`, `site_type`, `lng`, `lat`, `radius_m`, `min_photo`, `required`, `survey_order`, `note`) VALUES (6,2,5,'B01-山脚观测点','SAMPLE_POINT',116.26500000,40.04100000,60,4,1,1,NULL);
INSERT INTO `field_survey_site` (`site_id`, `task_id`, `parent_id`, `name`, `site_type`, `lng`, `lat`, `radius_m`, `min_photo`, `required`, `survey_order`, `note`) VALUES (7,2,5,'B02-100m观测点','SAMPLE_POINT',116.26650000,40.04250000,60,4,1,2,NULL);
INSERT INTO `field_survey_site` (`site_id`, `task_id`, `parent_id`, `name`, `site_type`, `lng`, `lat`, `radius_m`, `min_photo`, `required`, `survey_order`, `note`) VALUES (8,4,NULL,'走查线1','TRANSECT_LINE',NULL,NULL,0,0,1,1,NULL);
INSERT INTO `field_survey_site` (`site_id`, `task_id`, `parent_id`, `name`, `site_type`, `lng`, `lat`, `radius_m`, `min_photo`, `required`, `survey_order`, `note`) VALUES (9,4,8,'C01-湖面东侧','SAMPLE_POINT',115.87550000,40.41050000,100,5,1,1,NULL);
INSERT INTO `field_survey_site` (`site_id`, `task_id`, `parent_id`, `name`, `site_type`, `lng`, `lat`, `radius_m`, `min_photo`, `required`, `survey_order`, `note`) VALUES (10,4,8,'C02-芦苇边缘','SAMPLE_POINT',115.87850000,40.41150000,100,5,1,2,NULL);

-- ---------- field_task ----------
INSERT INTO `field_task` (`task_id`, `project_id`, `area_id`, `sub_area_id`, `task_no`, `name`, `exec_method`, `target_id`, `survey_goal`, `priority`, `start_time`, `end_time`, `leader_id`, `executor_id`, `scope_type`, `scope_json`, `plan_version`, `material_req`, `status`, `cancel_reason`, `deleted_flag`, `created_at`, `updated_at`) VALUES (1,1,1,NULL,'T-2025-001','西校区落叶乔木样方调查','GROUND',NULL,'10种常见乔木样方记录',2,'2025-11-01 09:00:00','2025-11-30 18:00:00',5,6,'FULL_AREA',NULL,1,NULL,'TO_START',NULL,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `field_task` (`task_id`, `project_id`, `area_id`, `sub_area_id`, `task_no`, `name`, `exec_method`, `target_id`, `survey_goal`, `priority`, `start_time`, `end_time`, `leader_id`, `executor_id`, `scope_type`, `scope_json`, `plan_version`, `material_req`, `status`, `cancel_reason`, `deleted_flag`, `created_at`, `updated_at`) VALUES (2,2,2,NULL,'T-2025-002','百望山南坡雀形目鸟类巡护','GROUND',NULL,'记录迁徙鸟类种群',2,'2025-11-05 07:00:00','2025-12-10 17:00:00',5,7,'FULL_AREA',NULL,1,NULL,'TO_START',NULL,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `field_task` (`task_id`, `project_id`, `area_id`, `sub_area_id`, `task_no`, `name`, `exec_method`, `target_id`, `survey_goal`, `priority`, `start_time`, `end_time`, `leader_id`, `executor_id`, `scope_type`, `scope_json`, `plan_version`, `material_req`, `status`, `cancel_reason`, `deleted_flag`, `created_at`, `updated_at`) VALUES (3,1,1,NULL,'T-2025-003','西校区高空影像样线拍摄','DRONE',NULL,'树冠层航拍，覆盖全校',3,'2025-11-15 13:00:00','2025-11-20 17:00:00',5,6,'FULL_AREA',NULL,1,NULL,'DRAFT',NULL,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `field_task` (`task_id`, `project_id`, `area_id`, `sub_area_id`, `task_no`, `name`, `exec_method`, `target_id`, `survey_goal`, `priority`, `start_time`, `end_time`, `leader_id`, `executor_id`, `scope_type`, `scope_json`, `plan_version`, `material_req`, `status`, `cancel_reason`, `deleted_flag`, `created_at`, `updated_at`) VALUES (4,3,3,NULL,'T-2025-004','野鸭湖雁形目越冬水鸟计数','GROUND',NULL,'同步计数，估种群规模',1,'2025-12-01 08:00:00','2025-12-05 17:00:00',8,9,'FULL_AREA',NULL,1,NULL,'TO_START',NULL,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');

-- ---------- biz_observation ----------
INSERT INTO `biz_observation` (`obs_id`, `observer_id`, `org_id`, `task_id`, `area_id`, `sub_area_id`, `site_id`, `species_id`, `tentative_name`, `obs_date`, `quantity`, `habitat`, `behavior`, `lng`, `lat`, `loc_source`, `loc_precision`, `description`, `public_scope`, `audit_status`, `deleted_flag`, `created_at`, `updated_at`) VALUES (1,6,1,1,1,NULL,2,4,NULL,'2025-11-02',1,'校园林荫','静止',116.34320000,40.01080000,'GPS',3.50,'东门入口处蒙古栎1株，高约10m','PRIVATE',1,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `biz_observation` (`obs_id`, `observer_id`, `org_id`, `task_id`, `area_id`, `sub_area_id`, `site_id`, `species_id`, `tentative_name`, `obs_date`, `quantity`, `habitat`, `behavior`, `lng`, `lat`, `loc_source`, `loc_precision`, `description`, `public_scope`, `audit_status`, `deleted_flag`, `created_at`, `updated_at`) VALUES (2,6,1,1,1,NULL,3,4,NULL,'2025-11-02',2,'校园广场','静止',116.34670000,40.01180000,'GPS',4.10,'主楼广场两侧各1株蒙古栎','PRIVATE',1,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `biz_observation` (`obs_id`, `observer_id`, `org_id`, `task_id`, `area_id`, `sub_area_id`, `site_id`, `species_id`, `tentative_name`, `obs_date`, `quantity`, `habitat`, `behavior`, `lng`, `lat`, `loc_source`, `loc_precision`, `description`, `public_scope`, `audit_status`, `deleted_flag`, `created_at`, `updated_at`) VALUES (3,7,1,2,2,NULL,6,1,NULL,'2025-11-06',3,'山地针阔混交林','在树枝上休息',116.26520000,40.04120000,'GPS',5.00,'3只喜鹊结伴在树上','PRIVATE',1,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `biz_observation` (`obs_id`, `observer_id`, `org_id`, `task_id`, `area_id`, `sub_area_id`, `site_id`, `species_id`, `tentative_name`, `obs_date`, `quantity`, `habitat`, `behavior`, `lng`, `lat`, `loc_source`, `loc_precision`, `description`, `public_scope`, `audit_status`, `deleted_flag`, `created_at`, `updated_at`) VALUES (4,7,1,2,2,NULL,7,3,NULL,'2025-11-06',1,'山脊裸岩区','盘旋高空',116.26700000,40.04280000,'GPS',6.00,'远处一只金雕在高空盘旋','PRIVATE',1,0,'2026-12-01 21:39:32','2026-12-03 15:56:45');
INSERT INTO `biz_observation` (`obs_id`, `observer_id`, `org_id`, `task_id`, `area_id`, `sub_area_id`, `site_id`, `species_id`, `tentative_name`, `obs_date`, `quantity`, `habitat`, `behavior`, `lng`, `lat`, `loc_source`, `loc_precision`, `description`, `public_scope`, `audit_status`, `deleted_flag`, `created_at`, `updated_at`) VALUES (5,9,2,4,3,NULL,9,10,NULL,'2025-12-03',25,'湖面开阔区','游泳',115.87580000,40.41080000,'GPS',8.20,'一群雁形目水鸟，待专家鉴定种类','PRIVATE',0,0,'2026-12-01 21:39:32','2026-12-01 21:39:32');

-- ---------- identify_task ----------
INSERT INTO `identify_task` (`task_id`, `submitter_id`, `media_type`, `sub_type`, `file_id`, `invoke_mode`, `status`, `started_at`, `finished_at`, `error_msg`, `created_at`) VALUES (1,10,'IMAGE','PLANT',1,'MOCK','SUCCESS','2026-12-01 21:39:32','2026-12-01 21:39:32',NULL,'2026-12-01 21:39:32');
INSERT INTO `identify_task` (`task_id`, `submitter_id`, `media_type`, `sub_type`, `file_id`, `invoke_mode`, `status`, `started_at`, `finished_at`, `error_msg`, `created_at`) VALUES (2,11,'IMAGE','ANIMAL',2,'MOCK','SUCCESS','2026-12-01 21:39:32','2026-12-01 21:39:32',NULL,'2026-12-01 21:39:32');
INSERT INTO `identify_task` (`task_id`, `submitter_id`, `media_type`, `sub_type`, `file_id`, `invoke_mode`, `status`, `started_at`, `finished_at`, `error_msg`, `created_at`) VALUES (3,10,'AUDIO','BIRD_VOICE',3,'MOCK','SUCCESS','2026-12-01 21:39:32','2026-12-01 21:39:32',NULL,'2026-12-01 21:39:32');

-- ---------- identify_result ----------
INSERT INTO `identify_result` (`result_id`, `task_id`, `species_id`, `individual_id`, `score`, `rank_num`, `annot_json`, `source`, `created_at`, `review_status`, `review_background`, `review_requested_at`) VALUES (1,1,6,NULL,0.9200,1,NULL,'MOCK','2026-12-01 21:39:32','NOT_REQUESTED',NULL,NULL);
INSERT INTO `identify_result` (`result_id`, `task_id`, `species_id`, `individual_id`, `score`, `rank_num`, `annot_json`, `source`, `created_at`, `review_status`, `review_background`, `review_requested_at`) VALUES (2,1,4,NULL,0.4500,2,NULL,'MOCK','2026-12-01 21:39:32','NOT_REQUESTED',NULL,NULL);
INSERT INTO `identify_result` (`result_id`, `task_id`, `species_id`, `individual_id`, `score`, `rank_num`, `annot_json`, `source`, `created_at`, `review_status`, `review_background`, `review_requested_at`) VALUES (3,2,1,NULL,0.8800,1,NULL,'MOCK','2026-12-01 21:39:32','NOT_REQUESTED',NULL,NULL);
INSERT INTO `identify_result` (`result_id`, `task_id`, `species_id`, `individual_id`, `score`, `rank_num`, `annot_json`, `source`, `created_at`, `review_status`, `review_background`, `review_requested_at`) VALUES (4,3,2,NULL,0.7800,1,NULL,'MOCK','2026-12-01 21:39:32','NOT_REQUESTED',NULL,NULL);

-- ---------- community_post ----------
INSERT INTO `community_post` (`post_id`, `author_id`, `category`, `title`, `content`, `obs_id`, `status`, `audit_comment`, `published_at`, `created_at`, `updated_at`) VALUES (1,10,'NOTE','校园里的银杏叶又黄了','今天在教学楼前看到几棵银杏叶全黄了，特别漂亮！',NULL,'PUBLISHED',NULL,NULL,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `community_post` (`post_id`, `author_id`, `category`, `title`, `content`, `obs_id`, `status`, `audit_comment`, `published_at`, `created_at`, `updated_at`) VALUES (2,11,'NOTE','百望山鸟类观察笔记 11.06','今天看到了金雕！太激动了！',NULL,'PUBLISHED',NULL,NULL,'2026-12-01 21:39:32','2026-12-01 21:39:32');
INSERT INTO `community_post` (`post_id`, `author_id`, `category`, `title`, `content`, `obs_id`, `status`, `audit_comment`, `published_at`, `created_at`, `updated_at`) VALUES (3,10,'IDENTIFY_REQUEST','帮我认一下这只鸟','今天在玉渊潭拍到的，请问是什么？',NULL,'PENDING',NULL,NULL,'2026-12-01 21:39:32','2026-12-01 21:39:32');

-- ---------- community_comment ----------
INSERT INTO `community_comment` (`comment_id`, `post_id`, `user_id`, `content`, `status`, `created_at`) VALUES (1,1,11,'是教学楼前那几棵吧？每年这个时间最美了',1,'2026-12-01 21:39:32');
INSERT INTO `community_comment` (`comment_id`, `post_id`, `user_id`, `content`, `status`, `created_at`) VALUES (2,2,3,'百望山能看到金雕实属难得，建议整理一下坐标',1,'2026-12-01 21:39:32');

-- ---------- community_like ----------
INSERT INTO `community_like` (`id`, `post_id`, `user_id`, `created_at`) VALUES (1,1,11,'2026-12-01 21:39:32');
INSERT INTO `community_like` (`id`, `post_id`, `user_id`, `created_at`) VALUES (2,2,10,'2026-12-01 21:39:32');
INSERT INTO `community_like` (`id`, `post_id`, `user_id`, `created_at`) VALUES (3,7,1,'2026-12-04 19:17:31');

-- ---------- expert_question ----------
INSERT INTO `expert_question` (`q_id`, `question_no`, `asker_id`, `expert_id`, `title`, `background`, `status`, `is_public`, `assigned_at`, `closed_at`, `created_at`) VALUES (1,'EQ-2025-0001',10,1,'如何提交有效的野外观察记录？','刚入门，想知道记录一条观察有哪些必填项','ANSWERED',1,NULL,NULL,'2026-12-01 21:39:32');
INSERT INTO `expert_question` (`q_id`, `question_no`, `asker_id`, `expert_id`, `title`, `background`, `status`, `is_public`, `assigned_at`, `closed_at`, `created_at`) VALUES (2,'EQ-2025-0002',11,2,'喜鹊和树麻雀叫声怎么区分？','经常在校园同时听到两种鸟叫','PROCESSING',0,NULL,NULL,'2026-12-01 21:39:32');

-- ---------- expert_reply ----------
INSERT INTO `expert_reply` (`reply_id`, `q_id`, `author_id`, `content`, `created_at`) VALUES (1,1,1,'观察记录建议至少包含：物种ID或暂定名、日期、经纬度、数量，加上照片或音频更易通过审核。坐标建议用WGS84十进制度，保留实测位置和精度。','2026-12-01 21:39:32');


-- =====================================================================
-- 修复：识别任务 1-3 引用的演示文件记录
-- 说明：本地库中这 3 条 biz_file 记录已被历史 09 脚本的
--       DELETE ... WHERE original_name LIKE 'demo-%' 删掉，导致识别历史图片 404。
--       这里按 war 内置素材补回，若不需要可整段删除。
-- =====================================================================
INSERT INTO `biz_file`
  (`file_id`, `original_name`, `stored_path`, `file_type`, `mime_type`, `file_size`, `uploader_id`, `created_at`)
VALUES
  (1, 'demo-plant.jpg', 'classpath:static/media/image/demo1.jpg', 'IMAGE', 'image/jpeg', 151839, 10, NOW()),
  (2, 'demo-bird.jpg',  'classpath:static/media/image/demo2.jpg', 'IMAGE', 'image/jpeg', 228405, 11, NOW()),
  (3, 'demo-bird.mp3',  'classpath:static/media/audio/demo-46.mp3', 'AUDIO', 'audio/mpeg', 213504, 10, NOW());