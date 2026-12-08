-- 复核课堂种子中四条物种标签和实拍内容不一致的样本。
-- 保留原图、样本和观察关联，将可准确识别的旧误标记录移出公开档案。
SET NAMES utf8mb4;

UPDATE biz_sample s
JOIN biz_file f ON f.file_id = s.file_id
JOIN biz_species sp ON sp.species_id = s.species_id
SET s.audit_status = 0
WHERE s.media_type = 'IMAGE' AND s.deleted_flag = 0 AND s.audit_status = 1
  AND (
       (s.sample_id = 1 AND s.file_id = 4 AND sp.latin_name = 'Ginkgo biloba'
           AND f.stored_path = 'classpath:static/media/image/demo-1.jpg')
    OR (s.sample_id = 2 AND s.file_id = 5 AND sp.latin_name = 'Broussonetia papyrifera'
           AND f.stored_path = 'classpath:static/media/image/demo-2.jpg')
    OR (s.sample_id = 3 AND s.file_id = 6 AND sp.latin_name = 'Quercus mongolica'
           AND f.stored_path = 'classpath:static/media/image/demo-3.jpg')
    OR (s.sample_id = 4 AND s.file_id = 7 AND sp.latin_name = 'Sophora japonica'
           AND f.stored_path = 'classpath:static/media/image/demo-4.jpg')
  );
