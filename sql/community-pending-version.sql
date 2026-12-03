-- 5号：已发布帖子的待审修改与审核操作者
-- 在已有库执行一次。新库直接用 schema.sql 即可。
USE senzhi_platform;

ALTER TABLE community_post
  ADD COLUMN auditor_id INT DEFAULT NULL COMMENT '最近一次审核操作者' AFTER audit_comment,
  ADD COLUMN pending_category VARCHAR(32) DEFAULT NULL COMMENT '待审修改的分类' AFTER auditor_id,
  ADD COLUMN pending_title VARCHAR(255) DEFAULT NULL COMMENT '待审修改的标题' AFTER pending_category,
  ADD COLUMN pending_content TEXT DEFAULT NULL COMMENT '待审修改的正文' AFTER pending_title,
  ADD COLUMN has_pending TINYINT NOT NULL DEFAULT 0 COMMENT '1=已发布帖子有待审修改' AFTER pending_content;

-- 补足至少 10 条社区内容。只在已有那 3 条演示帖的库上执行一次。
INSERT INTO community_post (author_id, category, title, content, status) VALUES
(10, 'SCIENCE', '银杏为什么秋天会变黄', '银杏叶片中的叶绿素在低温下分解，类胡萝卜素显出黄色。这是公开科普，游客应能直接看到。', 'PUBLISHED'),
(11, 'SCIENCE', '怎样记录一次有效观鸟', '记录日期、地点、数量和生境，尽量附上照片或叫声。坐标使用 WGS84。', 'PUBLISHED'),
(10, 'SCIENCE', '保护地观察请保持距离', '靠近巢区或停歇地时不要驱赶动物，用长焦拍摄，离开时恢复现场。', 'PUBLISHED'),
(11, 'NOTE', '玉渊潭本周水鸟公告', '本周湖面雁鸭类明显增多，欢迎补充观察，请勿投喂。', 'PUBLISHED'),
(10, 'NOTE', '社区发帖需先通过审核', '新帖先进入待审队列，管理员通过后才出现在公开列表。', 'PUBLISHED'),
(11, 'SCIENCE', '金雕和普通鵟的简单区别', '金雕体型更大，滑翔时翼指更明显。不确定时请提交识别求证。', 'PUBLISHED'),
(10, 'NOTE', '草稿箱使用说明', '保存草稿不会公开。提交审核后可在我的帖子里查看状态。', 'DRAFT'),
(11, 'NOTE', '待审示例：校园鸟鸣', '这段内容仍在审核中，游客列表里不应出现。', 'PENDING');
