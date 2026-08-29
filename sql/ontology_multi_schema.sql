-- 多库/多模式扫描 + 本体版本预留
ALTER TABLE t_ontology_macro
  ADD COLUMN is_default int DEFAULT 1 COMMENT '是否默认版本 1是0否' AFTER ontology_version;
ALTER TABLE t_ontology_macro
  ADD COLUMN version_seq int DEFAULT 1 COMMENT '版本序号' AFTER is_default;
ALTER TABLE t_ontology_chat_session
  ADD COLUMN selected_tables_json longtext NULL COMMENT '本次构建勾选的表' AFTER material_digest;
ALTER TABLE t_ontology_chat_session
  ADD COLUMN target_macro_id varchar(64) NULL COMMENT '目标宏观本体ID 预留多版本' AFTER selected_tables_json;
