-- =============================================================================
-- V2：将数据库自增 ID 迁移为业务侧生成的 23 位全数字字符串 ID
--
-- ID 结构：
--   4 位表前缀 + 19 位分布式序列
--
-- 迁移原则：
--   1. 已有数据保留原数值语义，补零到 19 位并加表前缀
--   2. 主键和 id 相关逻辑外键字段都改为 VARCHAR(23)
--   3. 删除数据库默认值与序列
--   4. 增加纯数字与定长约束
--   5. 不重建物理外键，表之间只保留逻辑外键
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. 删除外键约束
-- -----------------------------------------------------------------------------
ALTER TABLE user_credential DROP CONSTRAINT IF EXISTS user_credential_user_id_fkey;
ALTER TABLE research_topic DROP CONSTRAINT IF EXISTS research_topic_owner_id_fkey;
ALTER TABLE research_task DROP CONSTRAINT IF EXISTS research_task_topic_id_fkey;
ALTER TABLE research_task DROP CONSTRAINT IF EXISTS fk_research_task_workflow_template;
ALTER TABLE research_plan DROP CONSTRAINT IF EXISTS research_plan_task_id_fkey;
ALTER TABLE source_material DROP CONSTRAINT IF EXISTS source_material_topic_id_fkey;
ALTER TABLE source_material DROP CONSTRAINT IF EXISTS source_material_task_id_fkey;
ALTER TABLE document_chunk DROP CONSTRAINT IF EXISTS document_chunk_material_id_fkey;
ALTER TABLE agent_node_record DROP CONSTRAINT IF EXISTS agent_node_record_task_id_fkey;
ALTER TABLE tool_call_log DROP CONSTRAINT IF EXISTS tool_call_log_task_id_fkey;
ALTER TABLE tool_call_log DROP CONSTRAINT IF EXISTS tool_call_log_agent_node_id_fkey;
ALTER TABLE research_report DROP CONSTRAINT IF EXISTS research_report_task_id_fkey;
ALTER TABLE research_report DROP CONSTRAINT IF EXISTS research_report_topic_id_fkey;
ALTER TABLE evidence_ref DROP CONSTRAINT IF EXISTS evidence_ref_task_id_fkey;
ALTER TABLE evidence_ref DROP CONSTRAINT IF EXISTS evidence_ref_report_id_fkey;
ALTER TABLE evidence_ref DROP CONSTRAINT IF EXISTS evidence_ref_material_id_fkey;
ALTER TABLE evidence_ref DROP CONSTRAINT IF EXISTS evidence_ref_chunk_id_fkey;
ALTER TABLE report_snapshot DROP CONSTRAINT IF EXISTS report_snapshot_report_id_fkey;
ALTER TABLE export_task DROP CONSTRAINT IF EXISTS export_task_report_id_fkey;
ALTER TABLE audit_log DROP CONSTRAINT IF EXISTS audit_log_user_id_fkey;
ALTER TABLE task_event DROP CONSTRAINT IF EXISTS task_event_task_id_fkey;

-- -----------------------------------------------------------------------------
-- 2. 删除主键默认值和序列
-- -----------------------------------------------------------------------------
ALTER TABLE user_account ALTER COLUMN id DROP DEFAULT;
ALTER TABLE user_credential ALTER COLUMN id DROP DEFAULT;
ALTER TABLE source_provider ALTER COLUMN id DROP DEFAULT;
ALTER TABLE workflow_template ALTER COLUMN id DROP DEFAULT;
ALTER TABLE research_topic ALTER COLUMN id DROP DEFAULT;
ALTER TABLE research_task ALTER COLUMN id DROP DEFAULT;
ALTER TABLE research_plan ALTER COLUMN id DROP DEFAULT;
ALTER TABLE source_material ALTER COLUMN id DROP DEFAULT;
ALTER TABLE document_chunk ALTER COLUMN id DROP DEFAULT;
ALTER TABLE agent_node_record ALTER COLUMN id DROP DEFAULT;
ALTER TABLE tool_call_log ALTER COLUMN id DROP DEFAULT;
ALTER TABLE research_report ALTER COLUMN id DROP DEFAULT;
ALTER TABLE evidence_ref ALTER COLUMN id DROP DEFAULT;
ALTER TABLE report_snapshot ALTER COLUMN id DROP DEFAULT;
ALTER TABLE export_task ALTER COLUMN id DROP DEFAULT;
ALTER TABLE audit_log ALTER COLUMN id DROP DEFAULT;
ALTER TABLE task_event ALTER COLUMN id DROP DEFAULT;

DROP SEQUENCE IF EXISTS user_account_id_seq;
DROP SEQUENCE IF EXISTS user_credential_id_seq;
DROP SEQUENCE IF EXISTS source_provider_id_seq;
DROP SEQUENCE IF EXISTS workflow_template_id_seq;
DROP SEQUENCE IF EXISTS research_topic_id_seq;
DROP SEQUENCE IF EXISTS research_task_id_seq;
DROP SEQUENCE IF EXISTS research_plan_id_seq;
DROP SEQUENCE IF EXISTS source_material_id_seq;
DROP SEQUENCE IF EXISTS document_chunk_id_seq;
DROP SEQUENCE IF EXISTS agent_node_record_id_seq;
DROP SEQUENCE IF EXISTS tool_call_log_id_seq;
DROP SEQUENCE IF EXISTS research_report_id_seq;
DROP SEQUENCE IF EXISTS evidence_ref_id_seq;
DROP SEQUENCE IF EXISTS report_snapshot_id_seq;
DROP SEQUENCE IF EXISTS export_task_id_seq;
DROP SEQUENCE IF EXISTS audit_log_id_seq;
DROP SEQUENCE IF EXISTS task_event_id_seq;

-- -----------------------------------------------------------------------------
-- 3. 转换主键类型并补充前缀
-- -----------------------------------------------------------------------------
ALTER TABLE user_account ALTER COLUMN id TYPE VARCHAR(23) USING '0001' || lpad(id::text, 19, '0');
ALTER TABLE user_credential ALTER COLUMN id TYPE VARCHAR(23) USING '0002' || lpad(id::text, 19, '0');
ALTER TABLE source_provider ALTER COLUMN id TYPE VARCHAR(23) USING '0003' || lpad(id::text, 19, '0');
ALTER TABLE workflow_template ALTER COLUMN id TYPE VARCHAR(23) USING '0004' || lpad(id::text, 19, '0');
ALTER TABLE research_topic ALTER COLUMN id TYPE VARCHAR(23) USING '0005' || lpad(id::text, 19, '0');
ALTER TABLE research_task ALTER COLUMN id TYPE VARCHAR(23) USING '0006' || lpad(id::text, 19, '0');
ALTER TABLE research_plan ALTER COLUMN id TYPE VARCHAR(23) USING '0007' || lpad(id::text, 19, '0');
ALTER TABLE source_material ALTER COLUMN id TYPE VARCHAR(23) USING '0008' || lpad(id::text, 19, '0');
ALTER TABLE document_chunk ALTER COLUMN id TYPE VARCHAR(23) USING '0009' || lpad(id::text, 19, '0');
ALTER TABLE agent_node_record ALTER COLUMN id TYPE VARCHAR(23) USING '0010' || lpad(id::text, 19, '0');
ALTER TABLE tool_call_log ALTER COLUMN id TYPE VARCHAR(23) USING '0011' || lpad(id::text, 19, '0');
ALTER TABLE research_report ALTER COLUMN id TYPE VARCHAR(23) USING '0012' || lpad(id::text, 19, '0');
ALTER TABLE evidence_ref ALTER COLUMN id TYPE VARCHAR(23) USING '0013' || lpad(id::text, 19, '0');
ALTER TABLE report_snapshot ALTER COLUMN id TYPE VARCHAR(23) USING '0014' || lpad(id::text, 19, '0');
ALTER TABLE export_task ALTER COLUMN id TYPE VARCHAR(23) USING '0015' || lpad(id::text, 19, '0');
ALTER TABLE task_event ALTER COLUMN id TYPE VARCHAR(23) USING '0016' || lpad(id::text, 19, '0');
ALTER TABLE audit_log ALTER COLUMN id TYPE VARCHAR(23) USING '0017' || lpad(id::text, 19, '0');

-- -----------------------------------------------------------------------------
-- 4. 转换 id 相关逻辑外键字段类型并补充目标表前缀
-- -----------------------------------------------------------------------------
ALTER TABLE user_credential ALTER COLUMN user_id TYPE VARCHAR(23) USING CASE WHEN user_id IS NULL THEN NULL ELSE '0001' || lpad(user_id::text, 19, '0') END;
ALTER TABLE research_topic ALTER COLUMN owner_id TYPE VARCHAR(23) USING '0001' || lpad(owner_id::text, 19, '0');
ALTER TABLE research_task ALTER COLUMN topic_id TYPE VARCHAR(23) USING '0005' || lpad(topic_id::text, 19, '0');
ALTER TABLE research_task ALTER COLUMN workflow_template_id TYPE VARCHAR(23) USING CASE WHEN workflow_template_id IS NULL THEN NULL ELSE '0004' || lpad(workflow_template_id::text, 19, '0') END;
ALTER TABLE research_plan ALTER COLUMN task_id TYPE VARCHAR(23) USING '0006' || lpad(task_id::text, 19, '0');
ALTER TABLE source_material ALTER COLUMN topic_id TYPE VARCHAR(23) USING '0005' || lpad(topic_id::text, 19, '0');
ALTER TABLE source_material ALTER COLUMN task_id TYPE VARCHAR(23) USING CASE WHEN task_id IS NULL THEN NULL ELSE '0006' || lpad(task_id::text, 19, '0') END;
ALTER TABLE document_chunk ALTER COLUMN material_id TYPE VARCHAR(23) USING '0008' || lpad(material_id::text, 19, '0');
ALTER TABLE agent_node_record ALTER COLUMN task_id TYPE VARCHAR(23) USING '0006' || lpad(task_id::text, 19, '0');
ALTER TABLE tool_call_log ALTER COLUMN task_id TYPE VARCHAR(23) USING '0006' || lpad(task_id::text, 19, '0');
ALTER TABLE tool_call_log ALTER COLUMN agent_node_id TYPE VARCHAR(23) USING CASE WHEN agent_node_id IS NULL THEN NULL ELSE '0010' || lpad(agent_node_id::text, 19, '0') END;
ALTER TABLE research_report ALTER COLUMN task_id TYPE VARCHAR(23) USING '0006' || lpad(task_id::text, 19, '0');
ALTER TABLE research_report ALTER COLUMN topic_id TYPE VARCHAR(23) USING '0005' || lpad(topic_id::text, 19, '0');
ALTER TABLE evidence_ref ALTER COLUMN task_id TYPE VARCHAR(23) USING '0006' || lpad(task_id::text, 19, '0');
ALTER TABLE evidence_ref ALTER COLUMN report_id TYPE VARCHAR(23) USING CASE WHEN report_id IS NULL THEN NULL ELSE '0012' || lpad(report_id::text, 19, '0') END;
ALTER TABLE evidence_ref ALTER COLUMN material_id TYPE VARCHAR(23) USING '0008' || lpad(material_id::text, 19, '0');
ALTER TABLE evidence_ref ALTER COLUMN chunk_id TYPE VARCHAR(23) USING CASE WHEN chunk_id IS NULL THEN NULL ELSE '0009' || lpad(chunk_id::text, 19, '0') END;
ALTER TABLE report_snapshot ALTER COLUMN report_id TYPE VARCHAR(23) USING '0012' || lpad(report_id::text, 19, '0');
ALTER TABLE export_task ALTER COLUMN report_id TYPE VARCHAR(23) USING '0012' || lpad(report_id::text, 19, '0');
ALTER TABLE audit_log ALTER COLUMN user_id TYPE VARCHAR(23) USING CASE WHEN user_id IS NULL THEN NULL ELSE '0001' || lpad(user_id::text, 19, '0') END;
ALTER TABLE task_event ALTER COLUMN task_id TYPE VARCHAR(23) USING '0006' || lpad(task_id::text, 19, '0');

-- -----------------------------------------------------------------------------
-- 5. 增加主键格式约束
-- -----------------------------------------------------------------------------
ALTER TABLE user_account ADD CONSTRAINT chk_user_account_id_format CHECK (substring(id from 1 for 4) = '0001' AND id ~ '^[0-9]{23}$');
ALTER TABLE user_credential ADD CONSTRAINT chk_user_credential_id_format CHECK (substring(id from 1 for 4) = '0002' AND id ~ '^[0-9]{23}$');
ALTER TABLE source_provider ADD CONSTRAINT chk_source_provider_id_format CHECK (substring(id from 1 for 4) = '0003' AND id ~ '^[0-9]{23}$');
ALTER TABLE workflow_template ADD CONSTRAINT chk_workflow_template_id_format CHECK (substring(id from 1 for 4) = '0004' AND id ~ '^[0-9]{23}$');
ALTER TABLE research_topic ADD CONSTRAINT chk_research_topic_id_format CHECK (substring(id from 1 for 4) = '0005' AND id ~ '^[0-9]{23}$');
ALTER TABLE research_task ADD CONSTRAINT chk_research_task_id_format CHECK (substring(id from 1 for 4) = '0006' AND id ~ '^[0-9]{23}$');
ALTER TABLE research_plan ADD CONSTRAINT chk_research_plan_id_format CHECK (substring(id from 1 for 4) = '0007' AND id ~ '^[0-9]{23}$');
ALTER TABLE source_material ADD CONSTRAINT chk_source_material_id_format CHECK (substring(id from 1 for 4) = '0008' AND id ~ '^[0-9]{23}$');
ALTER TABLE document_chunk ADD CONSTRAINT chk_document_chunk_id_format CHECK (substring(id from 1 for 4) = '0009' AND id ~ '^[0-9]{23}$');
ALTER TABLE agent_node_record ADD CONSTRAINT chk_agent_node_record_id_format CHECK (substring(id from 1 for 4) = '0010' AND id ~ '^[0-9]{23}$');
ALTER TABLE tool_call_log ADD CONSTRAINT chk_tool_call_log_id_format CHECK (substring(id from 1 for 4) = '0011' AND id ~ '^[0-9]{23}$');
ALTER TABLE research_report ADD CONSTRAINT chk_research_report_id_format CHECK (substring(id from 1 for 4) = '0012' AND id ~ '^[0-9]{23}$');
ALTER TABLE evidence_ref ADD CONSTRAINT chk_evidence_ref_id_format CHECK (substring(id from 1 for 4) = '0013' AND id ~ '^[0-9]{23}$');
ALTER TABLE report_snapshot ADD CONSTRAINT chk_report_snapshot_id_format CHECK (substring(id from 1 for 4) = '0014' AND id ~ '^[0-9]{23}$');
ALTER TABLE export_task ADD CONSTRAINT chk_export_task_id_format CHECK (substring(id from 1 for 4) = '0015' AND id ~ '^[0-9]{23}$');
ALTER TABLE task_event ADD CONSTRAINT chk_task_event_id_format CHECK (substring(id from 1 for 4) = '0016' AND id ~ '^[0-9]{23}$');
ALTER TABLE audit_log ADD CONSTRAINT chk_audit_log_id_format CHECK (substring(id from 1 for 4) = '0017' AND id ~ '^[0-9]{23}$');

-- -----------------------------------------------------------------------------
-- 6. 增加 id 相关逻辑外键字段格式约束
-- -----------------------------------------------------------------------------
ALTER TABLE user_credential ADD CONSTRAINT chk_user_credential_user_id_format CHECK (substring(user_id from 1 for 4) = '0001' AND user_id ~ '^[0-9]{23}$');
ALTER TABLE research_topic ADD CONSTRAINT chk_research_topic_owner_id_format CHECK (substring(owner_id from 1 for 4) = '0001' AND owner_id ~ '^[0-9]{23}$');
ALTER TABLE research_task ADD CONSTRAINT chk_research_task_topic_id_format CHECK (substring(topic_id from 1 for 4) = '0005' AND topic_id ~ '^[0-9]{23}$');
ALTER TABLE research_task ADD CONSTRAINT chk_research_task_workflow_template_id_format CHECK (workflow_template_id IS NULL OR (substring(workflow_template_id from 1 for 4) = '0004' AND workflow_template_id ~ '^[0-9]{23}$'));
ALTER TABLE research_plan ADD CONSTRAINT chk_research_plan_task_id_format CHECK (substring(task_id from 1 for 4) = '0006' AND task_id ~ '^[0-9]{23}$');
ALTER TABLE source_material ADD CONSTRAINT chk_source_material_topic_id_format CHECK (substring(topic_id from 1 for 4) = '0005' AND topic_id ~ '^[0-9]{23}$');
ALTER TABLE source_material ADD CONSTRAINT chk_source_material_task_id_format CHECK (task_id IS NULL OR (substring(task_id from 1 for 4) = '0006' AND task_id ~ '^[0-9]{23}$'));
ALTER TABLE document_chunk ADD CONSTRAINT chk_document_chunk_material_id_format CHECK (substring(material_id from 1 for 4) = '0008' AND material_id ~ '^[0-9]{23}$');
ALTER TABLE agent_node_record ADD CONSTRAINT chk_agent_node_record_task_id_format CHECK (substring(task_id from 1 for 4) = '0006' AND task_id ~ '^[0-9]{23}$');
ALTER TABLE tool_call_log ADD CONSTRAINT chk_tool_call_log_task_id_format CHECK (substring(task_id from 1 for 4) = '0006' AND task_id ~ '^[0-9]{23}$');
ALTER TABLE tool_call_log ADD CONSTRAINT chk_tool_call_log_agent_node_id_format CHECK (agent_node_id IS NULL OR (substring(agent_node_id from 1 for 4) = '0010' AND agent_node_id ~ '^[0-9]{23}$'));
ALTER TABLE research_report ADD CONSTRAINT chk_research_report_task_id_format CHECK (substring(task_id from 1 for 4) = '0006' AND task_id ~ '^[0-9]{23}$');
ALTER TABLE research_report ADD CONSTRAINT chk_research_report_topic_id_format CHECK (substring(topic_id from 1 for 4) = '0005' AND topic_id ~ '^[0-9]{23}$');
ALTER TABLE evidence_ref ADD CONSTRAINT chk_evidence_ref_task_id_format CHECK (substring(task_id from 1 for 4) = '0006' AND task_id ~ '^[0-9]{23}$');
ALTER TABLE evidence_ref ADD CONSTRAINT chk_evidence_ref_report_id_format CHECK (report_id IS NULL OR (substring(report_id from 1 for 4) = '0012' AND report_id ~ '^[0-9]{23}$'));
ALTER TABLE evidence_ref ADD CONSTRAINT chk_evidence_ref_material_id_format CHECK (substring(material_id from 1 for 4) = '0008' AND material_id ~ '^[0-9]{23}$');
ALTER TABLE evidence_ref ADD CONSTRAINT chk_evidence_ref_chunk_id_format CHECK (chunk_id IS NULL OR (substring(chunk_id from 1 for 4) = '0009' AND chunk_id ~ '^[0-9]{23}$'));
ALTER TABLE report_snapshot ADD CONSTRAINT chk_report_snapshot_report_id_format CHECK (substring(report_id from 1 for 4) = '0012' AND report_id ~ '^[0-9]{23}$');
ALTER TABLE export_task ADD CONSTRAINT chk_export_task_report_id_format CHECK (substring(report_id from 1 for 4) = '0012' AND report_id ~ '^[0-9]{23}$');
ALTER TABLE audit_log ADD CONSTRAINT chk_audit_log_user_id_format CHECK (user_id IS NULL OR (substring(user_id from 1 for 4) = '0001' AND user_id ~ '^[0-9]{23}$'));
ALTER TABLE task_event ADD CONSTRAINT chk_task_event_task_id_format CHECK (substring(task_id from 1 for 4) = '0006' AND task_id ~ '^[0-9]{23}$');
