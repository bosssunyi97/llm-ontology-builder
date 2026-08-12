-- 数据源对象 / 数据源对象属性（cmict_metric）
-- 用于 Schema 扫描结果落库，尚未进入本体生成阶段

CREATE TABLE IF NOT EXISTS `t_data_source_object` (
  `id` varchar(64) NOT NULL COMMENT '主键ID',
  `ds_id` varchar(255) NOT NULL COMMENT '所属数据源ID',
  `table_schema` varchar(128) DEFAULT NULL COMMENT '库/模式名',
  `table_name` varchar(255) NOT NULL COMMENT '物理表名',
  `resource_name` varchar(512) DEFAULT NULL COMMENT '资源名称(可含schema.table)',
  `table_comment` varchar(1000) DEFAULT NULL COMMENT '表注释(物理表COMMENT)',
  `category` varchar(64) DEFAULT '数据表' COMMENT '类别',
  `column_count` int DEFAULT NULL COMMENT '字段数',
  `label` varchar(255) DEFAULT NULL COMMENT '业务名称(可选)',
  `description` text COMMENT '描述(人工补充/后续AI分析预留)',
  `scan_time` datetime DEFAULT NULL COMMENT '最近扫描时间',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT 0 COMMENT '是否已删除：0否1是',
  `creator_id` varchar(255) DEFAULT NULL COMMENT '创建人ID',
  `creator` varchar(255) DEFAULT NULL COMMENT '创建人姓名',
  `modifier_id` varchar(255) DEFAULT NULL COMMENT '编辑人ID',
  `modifier` varchar(255) DEFAULT NULL COMMENT '编辑人姓名',
  `tenant_id` varchar(255) DEFAULT NULL COMMENT '所属租户ID',
  PRIMARY KEY (`id`),
  KEY `idx_dso_ds_id` (`ds_id`),
  KEY `idx_dso_table` (`ds_id`, `table_schema`, `table_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据源对象(物理表元数据)';

CREATE TABLE IF NOT EXISTS `t_data_source_object_property` (
  `id` varchar(64) NOT NULL COMMENT '主键ID',
  `object_id` varchar(64) NOT NULL COMMENT '所属数据源对象ID',
  `ds_id` varchar(255) NOT NULL COMMENT '所属数据源ID(冗余便于查询)',
  `column_name` varchar(255) NOT NULL COMMENT '物理字段名',
  `data_type` varchar(128) DEFAULT NULL COMMENT '字段类型',
  `column_comment` varchar(1000) DEFAULT NULL COMMENT '库表字段注释',
  `description` text COMMENT '描述(人工补充)',
  `enum_values` text COMMENT '枚举值(人工补充,逗号分隔或JSON)',
  `is_pk` int DEFAULT 0 COMMENT '是否主键：0否1是',
  `is_nullable` int DEFAULT 1 COMMENT '是否可空：0否1是',
  `ordinal_position` int DEFAULT NULL COMMENT '字段序号',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT 0 COMMENT '是否已删除：0否1是',
  `creator_id` varchar(255) DEFAULT NULL COMMENT '创建人ID',
  `creator` varchar(255) DEFAULT NULL COMMENT '创建人姓名',
  `modifier_id` varchar(255) DEFAULT NULL COMMENT '编辑人ID',
  `modifier` varchar(255) DEFAULT NULL COMMENT '编辑人姓名',
  `tenant_id` varchar(255) DEFAULT NULL COMMENT '所属租户ID',
  PRIMARY KEY (`id`),
  KEY `idx_dsop_object_id` (`object_id`),
  KEY `idx_dsop_ds_id` (`ds_id`),
  KEY `idx_dsop_column` (`object_id`, `column_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据源对象属性(物理字段元数据)';

-- 若表已存在，可执行：
-- ALTER TABLE t_data_source_object ADD COLUMN `table_comment` varchar(1000) DEFAULT NULL COMMENT '表注释(物理表COMMENT)' AFTER `resource_name`;

-- ALTER TABLE t_data_source_object_property DROP COLUMN `business_name`;
