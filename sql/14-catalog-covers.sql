-- 为缺少可用图片的现有演示物种补充封面。请在 09 和 10 演示数据之后执行。
SET NAMES utf8mb4;
START TRANSACTION;

UPDATE biz_species AS species
JOIN (
    SELECT 9 AS species_id, 'Spilopelia chinensis' AS latin_name, '/media/image/demo-2.jpg' AS cover_url
    UNION ALL SELECT 10, 'Anas platyrhynchos', '/media/image/demo-3.jpg'
    UNION ALL SELECT 11, 'Corvus macrorhynchos', '/media/image/species-11-corvus-macrorhynchos.jpg'
    UNION ALL SELECT 12, 'Urocissa erythroryncha', '/media/image/species-12-urocissa-erythroryncha.jpg'
    UNION ALL SELECT 13, 'Hirundo rustica', '/media/image/species-13-hirundo-rustica.jpg'
    UNION ALL SELECT 14, 'Eophona migratoria', '/media/image/species-14-eophona-migratoria.jpg'
    UNION ALL SELECT 15, 'Phasianus colchicus', '/media/image/species-15-phasianus-colchicus.jpg'
    UNION ALL SELECT 16, 'Upupa epops', '/media/image/species-16-upupa-epops.jpg'
    UNION ALL SELECT 17, 'Alcedo atthis', '/media/image/species-17-alcedo-atthis.jpg'
    UNION ALL SELECT 18, 'Nycticorax nycticorax', '/media/image/species-18-nycticorax-nycticorax.jpg'
    UNION ALL SELECT 19, 'Lepus tolai', '/media/image/species-19-lepus-tolai.jpg'
    UNION ALL SELECT 20, 'Mustela sibirica', '/media/image/species-20-mustela-sibirica.jpg'
    UNION ALL SELECT 21, 'Pinus bungeana', '/media/image/species-21-pinus-bungeana.jpg'
    UNION ALL SELECT 22, 'Pinus tabuliformis', '/media/image/species-22-pinus-tabuliformis.jpg'
    UNION ALL SELECT 23, 'Platycladus orientalis', '/media/image/species-23-platycladus-orientalis.jpg'
    UNION ALL SELECT 24, 'Sophora japonica', '/media/image/species-24-sophora-japonica.jpg'
    UNION ALL SELECT 25, 'Populus tomentosa', '/media/image/species-25-populus-tomentosa.jpg'
    UNION ALL SELECT 26, 'Fraxinus chinensis', '/media/image/species-26-fraxinus-chinensis.jpg'
    UNION ALL SELECT 27, 'Lagerstroemia indica', '/media/image/species-27-lagerstroemia-indica.jpg'
    UNION ALL SELECT 28, 'Forsythia suspensa', '/media/image/species-28-forsythia-suspensa.jpg'
    UNION ALL SELECT 29, 'Prunus cerasifera', '/media/image/species-29-prunus-cerasifera.jpg'
    UNION ALL SELECT 30, 'Vitex negundo', '/media/image/species-30-vitex-negundo.jpg'
) AS cover
    ON cover.species_id = species.species_id
    AND CAST(cover.latin_name AS BINARY) = CAST(species.latin_name AS BINARY)
SET species.cover_url = cover.cover_url
WHERE species.audit_status = 1
    AND species.deleted_flag = 0
    AND TRIM(COALESCE(species.cover_url, '')) = ''
    AND NOT EXISTS (
        SELECT 1
        FROM biz_sample AS sample
        JOIN biz_file AS image_file ON image_file.file_id = sample.file_id
        WHERE sample.species_id = species.species_id
            AND sample.media_type = 'IMAGE'
            AND sample.audit_status = 1
            AND sample.deleted_flag = 0
            AND image_file.file_type = 'IMAGE'
            AND CAST(image_file.stored_path AS BINARY) LIKE 'classpath:%'
            -- 现有演示记录把构树照片关联给了国槐，保留该样本但补上正确的国槐封面。
            AND NOT (species.species_id = 24
                AND image_file.stored_path = 'classpath:static/media/image/demo-4.jpg')
    );

COMMIT;
