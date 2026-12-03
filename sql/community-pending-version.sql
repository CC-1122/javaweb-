-- 5号：已发布帖子的待审修改与审核操作者
-- 在已有库执行一次。新库直接用 schema.sql 即可。
USE senzhi_platform;

ALTER TABLE community_post
  ADD COLUMN auditor_id INT DEFAULT NULL COMMENT '最近一次审核操作者' AFTER audit_comment,
  ADD COLUMN pending_category VARCHAR(32) DEFAULT NULL COMMENT '待审修改的分类' AFTER auditor_id,
  ADD COLUMN pending_title VARCHAR(255) DEFAULT NULL COMMENT '待审修改的标题' AFTER pending_category,
  ADD COLUMN pending_content TEXT DEFAULT NULL COMMENT '待审修改的正文' AFTER pending_title,
  ADD COLUMN has_pending TINYINT NOT NULL DEFAULT 0 COMMENT '1=已发布帖子有待审修改' AFTER pending_content;
