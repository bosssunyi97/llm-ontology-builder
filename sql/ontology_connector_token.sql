-- 连接器凭证与生成连接器解耦：凭证单独存放，仅「更新凭证」时轮换
SET @exist_token := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 't_ontology_macro'
    AND COLUMN_NAME = 'connector_token'
);
SET @sql_token := IF(
  @exist_token = 0,
  'ALTER TABLE t_ontology_macro ADD COLUMN connector_token varchar(128) DEFAULT NULL COMMENT ''连接器凭证'' AFTER publish_time',
  'SELECT 1'
);
PREPARE stmt_token FROM @sql_token;
EXECUTE stmt_token;
DEALLOCATE PREPARE stmt_token;
