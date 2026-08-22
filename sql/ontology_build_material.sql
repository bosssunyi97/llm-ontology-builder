-- 本体生成：补充材料与简报
CREATE TABLE IF NOT EXISTS t_ontology_build_material (
  id varchar(64) NOT NULL,
  ds_id varchar(255) NOT NULL,
  session_id varchar(64) DEFAULT NULL,
  file_name varchar(255) NOT NULL,
  content_type varchar(128) DEFAULT NULL,
  file_size bigint DEFAULT 0,
  extracted_text longtext,
  create_time datetime DEFAULT NULL,
  deleted int DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_ds_deleted (ds_id, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='本体构建补充材料';

ALTER TABLE t_ontology_chat_session
  ADD COLUMN supplement_brief longtext NULL COMMENT '蒸馏后的补充简报JSON' AFTER user_note;
ALTER TABLE t_ontology_chat_session
  ADD COLUMN material_digest varchar(64) NULL COMMENT '文字+附件摘要hash' AFTER supplement_brief;
