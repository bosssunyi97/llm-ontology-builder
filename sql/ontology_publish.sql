-- 本体发布：宏观本体增加发布标识，并新增「本体应用」菜单
-- 可重复执行

-- 1. t_ontology_macro 发布标识
SET @exist_published := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 't_ontology_macro'
    AND COLUMN_NAME = 'published'
);
SET @sql_published := IF(
  @exist_published = 0,
  'ALTER TABLE t_ontology_macro ADD COLUMN published int DEFAULT 0 COMMENT ''是否已发布：0未发布 1已发布'' AFTER remark',
  'SELECT 1'
);
PREPARE stmt_published FROM @sql_published;
EXECUTE stmt_published;
DEALLOCATE PREPARE stmt_published;

SET @exist_publish_time := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 't_ontology_macro'
    AND COLUMN_NAME = 'publish_time'
);
SET @sql_publish_time := IF(
  @exist_publish_time = 0,
  'ALTER TABLE t_ontology_macro ADD COLUMN publish_time datetime DEFAULT NULL COMMENT ''发布时间'' AFTER published',
  'SELECT 1'
);
PREPARE stmt_publish_time FROM @sql_publish_time;
EXECUTE stmt_publish_time;
DEALLOCATE PREPARE stmt_publish_time;

-- 2. 「本体应用」菜单（挂在「本体预览」后）
INSERT INTO sys_menu (
  menu_id, menu_name, parent_id, order_num, path, component,
  query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, update_by, update_time, remark
)
SELECT
  2025, '本体应用', 2020, 4, 'apply', 'ontologyBuilder/apply/index',
  NULL, '', 1, 0, 'C', '0', '0', 'ontology:apply:list', 'guide',
  'admin', NOW(), '', NULL, '已发布本体列表，供其他 Agent 应用'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2025 OR (parent_id = 2020 AND path = 'apply'));
