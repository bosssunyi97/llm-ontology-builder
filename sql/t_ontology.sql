-- ������/΢�۱���cmict_metric��
-- ����ǰ׺ͳһ t_ontology*

CREATE TABLE IF NOT EXISTS `t_ontology_macro` (
  `id` varchar(64) NOT NULL COMMENT '����',
  `ds_id` varchar(255) NOT NULL COMMENT '����ԴID',
  `ontology_name` varchar(255) DEFAULT NULL COMMENT '��������',
  `ontology_version` varchar(32) DEFAULT '1.0' COMMENT '����汾',
  `ontology_json` longtext NOT NULL COMMENT '��۱���JSON',
  `model_id` bigint DEFAULT NULL COMMENT '��������ģ��ID',
  `status` varchar(32) DEFAULT 'CONFIRMED' COMMENT '״̬',
  `object_count` int DEFAULT '0' COMMENT '����������',
  `relation_count` int DEFAULT '0' COMMENT '��ϵ������',
  `action_count` int DEFAULT '0' COMMENT '�ж�������',
  `domain_count` int DEFAULT '0' COMMENT 'ҵ��������',
  `remark` varchar(500) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` int DEFAULT '0',
  `creator` varchar(64) DEFAULT NULL,
  `modifier` varchar(64) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ontology_macro_ds` (`ds_id`),
  KEY `idx_ontology_macro_ds` (`ds_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='��۱���(����Դ��)';

CREATE TABLE IF NOT EXISTS `t_ontology_object` (
  `id` varchar(64) NOT NULL COMMENT '����',
  `macro_id` varchar(64) NOT NULL COMMENT '��۱���ID',
  `ds_id` varchar(255) NOT NULL COMMENT '����ԴID',
  `object_code` varchar(128) NOT NULL COMMENT '���������',
  `object_name` varchar(255) DEFAULT NULL COMMENT '����������',
  `domain_id` varchar(128) DEFAULT NULL COMMENT 'ҵ����ID',
  `object_json` longtext NOT NULL COMMENT '΢�۶���JSON',
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` int DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_ontology_obj_ds` (`ds_id`),
  KEY `idx_ontology_obj_macro` (`macro_id`),
  KEY `idx_ontology_obj_code` (`ds_id`,`object_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='΢�۱���(�����༶)';


CREATE TABLE IF NOT EXISTS `t_ontology_chat_session` (
  `id` varchar(64) NOT NULL,
  `ds_id` varchar(255) NOT NULL,
  `model_id` bigint DEFAULT NULL,
  `status` varchar(32) DEFAULT 'DRAFT' COMMENT 'DRAFT/ANALYZED/GENERATING/GENERATED',
  `analyze_thinking` longtext,
  `analyze_content` longtext,
  `user_note` text,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` int DEFAULT 0,
  `creator` varchar(64) DEFAULT NULL,
  `modifier` varchar(64) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ontology_chat_ds` (`ds_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='本体构建会话(分析上下文)';

CREATE TABLE IF NOT EXISTS `t_ontology_chat_step` (
  `id` varchar(64) NOT NULL,
  `session_id` varchar(64) NOT NULL,
  `ds_id` varchar(255) NOT NULL,
  `phase` varchar(32) NOT NULL COMMENT 'analyze/generate',
  `step_id` varchar(128) NOT NULL,
  `title` varchar(255) DEFAULT NULL,
  `status` varchar(32) DEFAULT 'running',
  `thinking` longtext,
  `content` longtext,
  `result_json` longtext,
  `sort_no` int DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_ontology_step_session` (`session_id`),
  KEY `idx_ontology_step_ds` (`ds_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='本体构建步骤轨迹';
