-- 校正演示分类，保留现有物种和分类叶节点编号。重复执行时跳过已校正的路径。
SET NAMES utf8mb4;
START TRANSACTION;

SET @role3_ginkgo_source = 'https://www.worldfloraonline.org/taxon/wfo-0000795526';
SET @role3_magpie_source = 'https://www.itis.gov/servlet/SingleRpt/SingleRpt?search_topic=TSN&search_value=179720';

SET @role3_ginkgo_root = (
    SELECT division.parent_id
    FROM taxon_node AS class_node
    JOIN taxon_node AS division ON division.taxon_id = class_node.parent_id
    WHERE class_node.latin_name = 'Ginkgoopsida' AND class_node.category = 'PLANT'
      AND class_node.`rank` = 'CLASS' AND division.latin_name = 'Angiosperms'
      AND division.parent_id IS NOT NULL
    ORDER BY class_node.taxon_id
    LIMIT 1
);
INSERT INTO taxon_node (parent_id, cn_name, latin_name, `rank`, category, source, sort_order)
SELECT @role3_ginkgo_root, '银杏门', 'Ginkgophyta', 'PHYLUM', 'PLANT', @role3_ginkgo_source, 3
WHERE @role3_ginkgo_root IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM taxon_node
    WHERE parent_id = @role3_ginkgo_root AND latin_name = 'Ginkgophyta'
      AND `rank` = 'PHYLUM' AND category = 'PLANT'
  );
UPDATE taxon_node AS class_node
JOIN taxon_node AS old_division ON old_division.taxon_id = class_node.parent_id
JOIN taxon_node AS new_division ON new_division.parent_id = old_division.parent_id
    AND new_division.latin_name = 'Ginkgophyta' AND new_division.`rank` = 'PHYLUM'
    AND new_division.category = 'PLANT'
SET class_node.parent_id = new_division.taxon_id, class_node.source = @role3_ginkgo_source
WHERE class_node.latin_name = 'Ginkgoopsida' AND class_node.`rank` = 'CLASS'
  AND class_node.category = 'PLANT' AND old_division.latin_name = 'Angiosperms';

SET @role3_magpie_family = (
    SELECT family.taxon_id
    FROM taxon_node AS leaf
    JOIN taxon_node AS old_genus ON old_genus.taxon_id = leaf.parent_id
    JOIN taxon_node AS family ON family.taxon_id = old_genus.parent_id
    WHERE leaf.latin_name = 'Pica pica' AND leaf.category = 'ANIMAL'
      AND leaf.`rank` = 'SPECIES' AND old_genus.latin_name = 'Corvus'
      AND family.latin_name = 'Corvidae'
    ORDER BY family.taxon_id
    LIMIT 1
);
INSERT INTO taxon_node (parent_id, cn_name, latin_name, `rank`, category, source, sort_order)
SELECT @role3_magpie_family, '鹊属', 'Pica', 'GENUS', 'ANIMAL', @role3_magpie_source, 2
WHERE @role3_magpie_family IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM taxon_node
    WHERE parent_id = @role3_magpie_family AND latin_name = 'Pica'
      AND `rank` = 'GENUS' AND category = 'ANIMAL'
  );
UPDATE taxon_node AS leaf
JOIN taxon_node AS old_genus ON old_genus.taxon_id = leaf.parent_id
JOIN taxon_node AS family ON family.taxon_id = old_genus.parent_id
JOIN taxon_node AS new_genus ON new_genus.parent_id = family.taxon_id
    AND new_genus.latin_name = 'Pica' AND new_genus.`rank` = 'GENUS'
    AND new_genus.category = 'ANIMAL'
SET leaf.parent_id = new_genus.taxon_id, leaf.source = @role3_magpie_source
WHERE leaf.latin_name = 'Pica pica' AND leaf.`rank` = 'SPECIES'
  AND leaf.category = 'ANIMAL' AND old_genus.latin_name = 'Corvus'
  AND family.latin_name = 'Corvidae';

UPDATE taxon_node
SET cn_name = '脊索动物门', source = @role3_magpie_source
WHERE latin_name = 'Chordata' AND cn_name = '脊椎动物门'
  AND `rank` = 'PHYLUM' AND category = 'ANIMAL';
UPDATE biz_species
SET description = REPLACE(description, '分类路径：动物界/脊椎动物门/', '分类路径：动物界/脊索动物门/')
WHERE category = 'ANIMAL' AND description LIKE '分类路径：动物界/脊椎动物门/%';

COMMIT;
