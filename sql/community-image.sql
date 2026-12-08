-- 社区发帖配图。已有库执行一次；列已存在时会报错，可忽略。
ALTER TABLE community_post
  ADD COLUMN image_file_id INT DEFAULT NULL COMMENT '观察照片，对应 biz_file.file_id' AFTER content;
