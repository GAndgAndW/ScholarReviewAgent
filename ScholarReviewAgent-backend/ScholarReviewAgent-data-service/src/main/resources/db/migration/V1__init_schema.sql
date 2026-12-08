-- =============================================================================
-- ScholarReviewAgent V1 初始化表结构脚本
-- =============================================================================
--
-- 文件用途：
--   初始化 ScholarReviewAgent 项目所需的 PostgreSQL 业务表、向量表、索引和基础数据。
--
-- 适用环境：
--   PostgreSQL 16 + PGVector 0.8.x
--   当前本地数据库：deep_research
--
-- 推荐使用方式：
--   后续接入 Flyway 后，由 Spring Boot 启动时自动执行。
--   Flyway 默认扫描 classpath:db/migration 目录。
--   本文件位于：
--     ScholarReviewAgent-data-service/src/main/resources/db/migration/V1__init_schema.sql
--
-- 命名说明：
--   V1           表示 Versioned Migration，版本号为 1。
--   __           是 Flyway 规定的版本号与描述之间的固定分隔符。
--   init_schema  是这次迁移的描述，表示初始化数据库结构。
--   .sql         表示这是 SQL 迁移脚本。
--
-- 重要约束：
--   1. 本脚本一旦被 Flyway 执行过，就不要再修改内容。
--   2. 后续表结构变更必须新增 V2__xxx.sql、V3__xxx.sql。
--   3. Flyway 会记录脚本校验和，修改已执行脚本会导致 checksum 校验失败。
--   4. 本脚本面向空库初始化；如果数据库中已有同名表，请先人工确认再执行。
--   5. 如果旧版 V1 已执行，请勿直接覆盖已执行脚本；应新增 V2 迁移脚本应用相同变更。
--
-- 向量维度说明：
--   document_chunk.embedding 使用 vector(1024)。
--   当前默认 Embedding 模型按 1024 维设计。
--   如果未来更换 Embedding 模型且维度不同，需要新增迁移脚本处理，不能直接修改本文件。
--
-- =============================================================================


-- -----------------------------------------------------------------------------
-- 0. 启用 PGVector 扩展
-- -----------------------------------------------------------------------------
-- PGVector 是 PostgreSQL 的向量扩展，用于支持 vector 类型、向量相似度计算和向量索引。
-- document_chunk 表中的 embedding 字段依赖该扩展。
-- -----------------------------------------------------------------------------

CREATE EXTENSION IF NOT EXISTS vector;


-- =============================================================================
-- 1. 用户、来源与凭据相关表
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1.1 用户账号表：user_account
-- -----------------------------------------------------------------------------
-- 用途：
--   保存系统用户基础信息。
--   当前项目首期可能不会开放完整注册登录，但该表是所有业务资源归属的基础。
--
-- 设计要点：
--   - username 唯一，用于登录名或外部身份映射。
--   - role 区分普通用户和管理员。
--   - status 控制用户是否可用。
--   - password_hash 保存密码哈希，不保存明文密码。
-- -----------------------------------------------------------------------------

CREATE TABLE user_account
(
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(64)  NOT NULL UNIQUE,
    display_name  VARCHAR(128),
    password_hash TEXT,
    email         VARCHAR(128),
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER',
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_user_account_role CHECK (role IN ('USER', 'ADMIN')),
    CONSTRAINT chk_user_account_status CHECK (status IN ('ACTIVE', 'DISABLED'))
);

COMMENT ON TABLE user_account IS '用户账号表：保存用户基础身份、角色与状态';
COMMENT ON COLUMN user_account.id IS '用户唯一 ID，主键';
COMMENT ON COLUMN user_account.username IS '用户登录名，唯一';
COMMENT ON COLUMN user_account.display_name IS '用户显示名称';
COMMENT ON COLUMN user_account.password_hash IS '密码哈希，禁止存储明文密码';
COMMENT ON COLUMN user_account.email IS '用户邮箱';
COMMENT ON COLUMN user_account.role IS '用户角色：USER 普通用户，ADMIN 管理员';
COMMENT ON COLUMN user_account.status IS '账号状态：ACTIVE 启用，DISABLED 禁用';
COMMENT ON COLUMN user_account.created_at IS '记录创建时间';
COMMENT ON COLUMN user_account.updated_at IS '记录最后更新时间';


-- -----------------------------------------------------------------------------
-- 1.2 资料来源提供方表：source_provider
-- -----------------------------------------------------------------------------
-- 用途：
--   统一管理外部资料来源和模型服务提供方。
--   例如 CNKI、万方、OpenAlex、Crossref、网页搜索、本地 PDF、DashScope。
--
-- 设计要点：
--   - name 是系统内部使用的唯一标识。
--   - display_name 是控制台展示名称。
--   - provider_type 区分学术库、网页、本地文件、AI 服务、工具服务。
--   - auth_type 描述该提供方通常需要哪种认证方式。
--   - config_json 保存非敏感基础配置，敏感凭据应放入 user_credential。
-- -----------------------------------------------------------------------------

CREATE TABLE source_provider
(
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(64)  NOT NULL UNIQUE,
    display_name  VARCHAR(128) NOT NULL,
    provider_type VARCHAR(32)  NOT NULL DEFAULT 'ACADEMIC',
    auth_type     VARCHAR(32)  NOT NULL DEFAULT 'NONE',
    base_url      TEXT,
    config_json   JSONB        NOT NULL DEFAULT '{}'::jsonb,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_source_provider_type CHECK (provider_type IN ('ACADEMIC', 'WEB', 'LOCAL', 'AI', 'TOOL')),
    CONSTRAINT chk_source_provider_auth CHECK (auth_type IN ('NONE', 'API_KEY', 'OAUTH', 'BASIC'))
);

COMMENT ON TABLE source_provider IS '资料来源提供方配置表';
COMMENT ON COLUMN source_provider.id IS '提供方唯一 ID';
COMMENT ON COLUMN source_provider.name IS '提供方系统标识，例如 CNKI、OPENALEX、WEB_SEARCH';
COMMENT ON COLUMN source_provider.display_name IS '提供方展示名称';
COMMENT ON COLUMN source_provider.provider_type IS '提供方类型：ACADEMIC 学术库，WEB 网页，LOCAL 本地文件，AI 模型服务，TOOL 工具';
COMMENT ON COLUMN source_provider.auth_type IS '认证方式：NONE 无认证，API_KEY，OAUTH，BASIC';
COMMENT ON COLUMN source_provider.base_url IS '提供方基础访问地址';
COMMENT ON COLUMN source_provider.config_json IS '非敏感基础配置，JSON 格式';
COMMENT ON COLUMN source_provider.enabled IS '是否启用该提供方';
COMMENT ON COLUMN source_provider.created_at IS '记录创建时间';
COMMENT ON COLUMN source_provider.updated_at IS '记录最后更新时间';


-- -----------------------------------------------------------------------------
-- 1.3 用户凭据表：user_credential
-- -----------------------------------------------------------------------------
-- 用途：
--   保存用户自建的第三方 API Key 或平台凭据。
--
-- 设计要点：
--   - secret_cipher 必须保存加密后的密文，禁止保存明文。
--   - secret_tail 仅保存尾号，用于控制台脱敏展示。
--   - user_id + provider 唯一，避免同一用户重复配置同一提供方。
-- -----------------------------------------------------------------------------

CREATE TABLE user_credential
(
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT      NOT NULL REFERENCES user_account(id),
    provider      VARCHAR(64) NOT NULL,
    secret_cipher TEXT        NOT NULL,
    secret_tail   VARCHAR(16),
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    expires_at    TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_user_credential_status CHECK (status IN ('ACTIVE', 'INVALID', 'DISABLED'))
);

CREATE UNIQUE INDEX uk_user_credential_user_provider
    ON user_credential (user_id, provider);

COMMENT ON TABLE user_credential IS '用户第三方平台凭据表，密钥必须加密存储';
COMMENT ON COLUMN user_credential.id IS '凭据唯一 ID';
COMMENT ON COLUMN user_credential.user_id IS '所属用户 ID';
COMMENT ON COLUMN user_credential.provider IS '凭据对应的提供方标识，例如 CNKI、WANFANG、DASHSCOPE';
COMMENT ON COLUMN user_credential.secret_cipher IS '加密后的 API Key 或凭据密文，禁止明文存储';
COMMENT ON COLUMN user_credential.secret_tail IS '凭据尾号，用于脱敏展示';
COMMENT ON COLUMN user_credential.status IS '凭据状态：ACTIVE 有效，INVALID 已失效，DISABLED 已禁用';
COMMENT ON COLUMN user_credential.expires_at IS '凭据过期时间，可为空';
COMMENT ON COLUMN user_credential.created_at IS '记录创建时间';
COMMENT ON COLUMN user_credential.updated_at IS '记录最后更新时间';


-- =============================================================================
-- 2. 调研专题、任务与计划
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 2.1 调研专题表：research_topic
-- -----------------------------------------------------------------------------
-- 用途：
--   保存用户创建的调研专题，是调研任务的顶层业务对象。
--
-- 设计要点：
--   - owner_id 用于多用户隔离。
--   - preferences 保存资料类型、来源偏好等结构化配置。
--   - exclude_keywords 保存排除关键词。
--   - 删除专题使用 status=DELETED 和 deleted_at，默认软删除。
-- -----------------------------------------------------------------------------

CREATE TABLE research_topic
(
    id               BIGSERIAL PRIMARY KEY,
    owner_id         BIGINT       NOT NULL REFERENCES user_account(id),
    name             VARCHAR(255) NOT NULL,
    topic            TEXT         NOT NULL,
    time_range       VARCHAR(64),
    preferences      JSONB        NOT NULL DEFAULT '{}'::jsonb,
    exclude_keywords JSONB        NOT NULL DEFAULT '[]'::jsonb,
    status           VARCHAR(20)  NOT NULL DEFAULT 'NORMAL',
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at       TIMESTAMPTZ,
    CONSTRAINT chk_research_topic_status CHECK (status IN ('NORMAL', 'DELETED'))
);

CREATE INDEX idx_research_topic_owner_status_created
    ON research_topic (owner_id, status, created_at);

COMMENT ON TABLE research_topic IS '调研专题表：用户调研任务的顶层业务对象';
COMMENT ON COLUMN research_topic.id IS '专题唯一 ID';
COMMENT ON COLUMN research_topic.owner_id IS '专题所属用户 ID，用于数据隔离';
COMMENT ON COLUMN research_topic.name IS '专题名称';
COMMENT ON COLUMN research_topic.topic IS '调研主题详细描述';
COMMENT ON COLUMN research_topic.time_range IS '资料时间范围，例如 2020-2026';
COMMENT ON COLUMN research_topic.preferences IS '资料类型、来源偏好等 JSON 配置';
COMMENT ON COLUMN research_topic.exclude_keywords IS '排除关键词列表，JSON 数组';
COMMENT ON COLUMN research_topic.status IS '专题状态：NORMAL 正常，DELETED 已删除';
COMMENT ON COLUMN research_topic.created_at IS '记录创建时间';
COMMENT ON COLUMN research_topic.updated_at IS '记录最后更新时间';
COMMENT ON COLUMN research_topic.deleted_at IS '软删除时间';


-- -----------------------------------------------------------------------------
-- 2.2 调研任务表：research_task
-- -----------------------------------------------------------------------------
-- 用途：
--   保存一次异步调研任务的状态机信息。
--
-- 状态说明：
--   CREATED    已创建
--   PLANNING   正在规划
--   RETRIEVING 正在检索资料
--   EVALUATING 正在评价资料
--   READING    正在精读资料
--   FUSING     正在融合比对
--   WRITING    正在生成报告
--   VALIDATING 正在校验引用与格式
--   COMPLETED  已完成
--   RETRYING   重试中
--   FAILED     失败
--   CANCELLED  用户取消
-- -----------------------------------------------------------------------------

CREATE TABLE research_task
(
    id                   BIGSERIAL PRIMARY KEY,
    topic_id             BIGINT      NOT NULL REFERENCES research_topic(id),
    workflow_template_id BIGINT,
    status               VARCHAR(32) NOT NULL DEFAULT 'CREATED',
    current_node         VARCHAR(64),
    retrieval_round      INTEGER     NOT NULL DEFAULT 0,
    max_retrieval_rounds INTEGER     NOT NULL DEFAULT 2,
    retry_count          INTEGER     NOT NULL DEFAULT 0,
    max_retry_count      INTEGER     NOT NULL DEFAULT 3,
    error_message        TEXT,
    started_at           TIMESTAMPTZ,
    finished_at          TIMESTAMPTZ,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_research_task_status CHECK (
        status IN (
                  'CREATED',
                  'PLANNING',
                  'RETRIEVING',
                  'EVALUATING',
                  'READING',
                  'FUSING',
                  'WRITING',
                  'VALIDATING',
                  'COMPLETED',
                  'RETRYING',
                  'FAILED',
                  'CANCELLED'
            )
        )
);

CREATE INDEX idx_research_task_topic_status
    ON research_task (topic_id, status);

CREATE INDEX idx_research_task_status_created
    ON research_task (status, created_at);

COMMENT ON TABLE research_task IS '调研任务表：记录任务状态机执行过程';
COMMENT ON COLUMN research_task.id IS '任务唯一 ID';
COMMENT ON COLUMN research_task.topic_id IS '所属专题 ID';
COMMENT ON COLUMN research_task.workflow_template_id IS '使用的 Agent 工作流模板 ID，外键在 workflow_template 建表后补充';
COMMENT ON COLUMN research_task.status IS '当前任务状态：CREATED、PLANNING、RETRIEVING、EVALUATING、READING、FUSING、WRITING、VALIDATING、COMPLETED、RETRYING、FAILED、CANCELLED';
COMMENT ON COLUMN research_task.current_node IS '当前执行的 Agent 节点或流程节点';
COMMENT ON COLUMN research_task.retrieval_round IS '当前检索或补检轮次';
COMMENT ON COLUMN research_task.max_retrieval_rounds IS '允许的最大检索或补检轮次，用于控制成本';
COMMENT ON COLUMN research_task.retry_count IS '当前已重试次数';
COMMENT ON COLUMN research_task.max_retry_count IS '允许的最大重试次数';
COMMENT ON COLUMN research_task.error_message IS '最近一次失败原因';
COMMENT ON COLUMN research_task.started_at IS '任务开始时间';
COMMENT ON COLUMN research_task.finished_at IS '任务完成、失败或取消的结束时间';
COMMENT ON COLUMN research_task.created_at IS '记录创建时间';
COMMENT ON COLUMN research_task.updated_at IS '记录最后更新时间';


-- -----------------------------------------------------------------------------
-- 2.3 调研计划表：research_plan
-- -----------------------------------------------------------------------------
-- 用途：
--   保存规划 Agent 输出的结构化调研计划。
--
-- 设计要点：
--   - 同一任务可以有多个版本，支持重规划。
--   - plan_json 保存规划结果，不拆成固定字段，保持灵活性。
-- -----------------------------------------------------------------------------

CREATE TABLE research_plan
(
    id         BIGSERIAL PRIMARY KEY,
    task_id    BIGINT      NOT NULL REFERENCES research_task(id),
    version    INTEGER     NOT NULL DEFAULT 1,
    plan_json  JSONB       NOT NULL,
    status     VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_research_plan_status CHECK (status IN ('ACTIVE', 'SUPERSEDED'))
);

CREATE UNIQUE INDEX uk_research_plan_task_version
    ON research_plan (task_id, version);

COMMENT ON TABLE research_plan IS '调研计划表：保存规划 Agent 生成的结构化计划';
COMMENT ON COLUMN research_plan.id IS '计划唯一 ID';
COMMENT ON COLUMN research_plan.task_id IS '所属任务 ID';
COMMENT ON COLUMN research_plan.version IS '计划版本号，同一任务内唯一';
COMMENT ON COLUMN research_plan.plan_json IS '结构化调研计划 JSON';
COMMENT ON COLUMN research_plan.status IS '计划状态：ACTIVE 当前有效，SUPERSEDED 已被新版本替代';
COMMENT ON COLUMN research_plan.created_at IS '记录创建时间';


-- =============================================================================
-- 3. 资料、文档分片与向量表
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 3.1 资料元数据表：source_material
-- -----------------------------------------------------------------------------
-- 用途：
--   保存调研过程中收集到的资料元数据。
--
-- 资料类型：
--   AUTHORITATIVE  权威库，例如 CNKI、万方
--   OPEN_ACADEMIC  开放学术源，例如 OpenAlex、Crossref
--   WEB            网页搜索结果
--   PDF            用户上传或本地 PDF
--
-- 设计要点：
--   - provider + external_id 用于避免同一来源资料重复入库。
--   - quality_score 和 relevance_score 用于评估 Agent 打分。
--   - raw_metadata 保留来源平台返回的原始元数据。
-- -----------------------------------------------------------------------------

CREATE TABLE source_material
(
    id              BIGSERIAL PRIMARY KEY,
    topic_id        BIGINT       NOT NULL REFERENCES research_topic(id),
    task_id         BIGINT       REFERENCES research_task(id),
    title           VARCHAR(512) NOT NULL,
    url             TEXT,
    doi             VARCHAR(128),
    external_id     VARCHAR(128),
    source_type     VARCHAR(32)  NOT NULL,
    provider        VARCHAR(64)  NOT NULL,
    published_at    TIMESTAMPTZ,
    authors_json    JSONB        NOT NULL DEFAULT '[]'::jsonb,
    abstract_text   TEXT,
    quality_score   NUMERIC(5, 4),
    relevance_score NUMERIC(5, 4),
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    raw_metadata    JSONB        NOT NULL DEFAULT '{}'::jsonb,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_source_material_type CHECK (
        source_type IN ('AUTHORITATIVE', 'OPEN_ACADEMIC', 'WEB', 'PDF')
        ),
    CONSTRAINT chk_source_material_status CHECK (status IN ('ACTIVE', 'FILTERED', 'DELETED')),
    CONSTRAINT chk_source_material_quality CHECK (
        quality_score IS NULL OR (quality_score >= 0 AND quality_score <= 1)
        ),
    CONSTRAINT chk_source_material_relevance CHECK (
        relevance_score IS NULL OR (relevance_score >= 0 AND relevance_score <= 1)
        )
);

CREATE INDEX idx_source_material_topic_type
    ON source_material (topic_id, source_type);

CREATE INDEX idx_source_material_topic_status
    ON source_material (topic_id, status);

CREATE INDEX idx_source_material_task
    ON source_material (task_id);

CREATE INDEX idx_source_material_doi
    ON source_material (doi);

CREATE INDEX idx_source_material_url
    ON source_material (url);

CREATE UNIQUE INDEX uk_source_material_provider_external
    ON source_material (provider, external_id);

COMMENT ON TABLE source_material IS '调研资料元数据表';
COMMENT ON COLUMN source_material.id IS '资料唯一 ID';
COMMENT ON COLUMN source_material.topic_id IS '所属专题 ID';
COMMENT ON COLUMN source_material.task_id IS '采集该资料的任务 ID，可为空表示跨任务共享资料';
COMMENT ON COLUMN source_material.title IS '资料标题';
COMMENT ON COLUMN source_material.url IS '资料原始链接';
COMMENT ON COLUMN source_material.doi IS '文献 DOI';
COMMENT ON COLUMN source_material.external_id IS '来源平台上的外部 ID；本地 PDF 可存对象存储对象键';
COMMENT ON COLUMN source_material.source_type IS '资料类型：AUTHORITATIVE、OPEN_ACADEMIC、WEB、PDF';
COMMENT ON COLUMN source_material.provider IS '具体来源标识，例如 CNKI、OPENALEX、WEB_SEARCH';
COMMENT ON COLUMN source_material.published_at IS '资料发布时间';
COMMENT ON COLUMN source_material.authors_json IS '作者列表 JSON';
COMMENT ON COLUMN source_material.abstract_text IS '摘要文本';
COMMENT ON COLUMN source_material.quality_score IS '质量评分，范围 0 到 1';
COMMENT ON COLUMN source_material.relevance_score IS '相关性评分，范围 0 到 1';
COMMENT ON COLUMN source_material.status IS '资料状态：ACTIVE 有效，FILTERED 被过滤，DELETED 已删除';
COMMENT ON COLUMN source_material.raw_metadata IS '来源平台原始元数据 JSON；本地 PDF 的文件名、大小、页数等信息可存于此，敏感字段必须脱敏';
COMMENT ON COLUMN source_material.created_at IS '记录创建时间';
COMMENT ON COLUMN source_material.updated_at IS '记录最后更新时间';


-- -----------------------------------------------------------------------------
-- 3.2 文档分片与向量表：document_chunk
-- -----------------------------------------------------------------------------
-- 用途：
--   保存资料切片文本及其向量表示，是 RAG 检索的核心表。
--
-- 设计要点：
--   - material_id + chunk_index 唯一，防止同一资料重复分片。
--   - embedding 为 1024 维向量。
--   - page_no / url_anchor 用于报告证据定位。
--   - token_count 用于成本控制和上下文长度计算。
--   - HNSW 索引用于相似度检索。
-- -----------------------------------------------------------------------------

CREATE TABLE document_chunk
(
    id            BIGSERIAL PRIMARY KEY,
    material_id   BIGINT      NOT NULL REFERENCES source_material(id),
    chunk_index   INTEGER     NOT NULL,
    section_title VARCHAR(255),
    content       TEXT        NOT NULL,
    embedding     vector(1024),
    page_no       INTEGER,
    url_anchor    TEXT,
    token_count   INTEGER,
    metadata      JSONB       NOT NULL DEFAULT '{}'::jsonb,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX uk_document_chunk_material_index
    ON document_chunk (material_id, chunk_index);

CREATE INDEX idx_document_chunk_material_page
    ON document_chunk (material_id, page_no);

CREATE INDEX idx_document_chunk_embedding_hnsw
    ON document_chunk USING hnsw (embedding vector_cosine_ops);

COMMENT ON TABLE document_chunk IS '文档分片与向量表：RAG 检索的核心数据表';
COMMENT ON COLUMN document_chunk.id IS '分片唯一 ID';
COMMENT ON COLUMN document_chunk.material_id IS '所属资料 ID';
COMMENT ON COLUMN document_chunk.chunk_index IS '同一资料内的分片序号，从 0 或 1 开始均可，但需保持一致';
COMMENT ON COLUMN document_chunk.section_title IS '分片所属章节标题';
COMMENT ON COLUMN document_chunk.content IS '分片文本内容';
COMMENT ON COLUMN document_chunk.embedding IS '文本向量，1024 维，使用 PGVector';
COMMENT ON COLUMN document_chunk.page_no IS 'PDF 页码，网页资料可为空';
COMMENT ON COLUMN document_chunk.url_anchor IS '网页锚点或定位信息';
COMMENT ON COLUMN document_chunk.token_count IS '分片 token 数量，用于成本与上下文控制';
COMMENT ON COLUMN document_chunk.metadata IS '分片附加元数据 JSON';
COMMENT ON COLUMN document_chunk.created_at IS '记录创建时间';


-- =============================================================================
-- 4. Agent 执行与工具调用日志
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 4.1 Agent 节点执行记录表：agent_node_record
-- -----------------------------------------------------------------------------
-- 用途：
--   记录每个任务中各个 Agent 节点的执行情况。
--
-- 设计要点：
--   - agent_type 表示规划、检索、评估、精读、融合、写作、校验等 Agent。
--   - input_summary / output_summary 只保存摘要，避免把完整大模型上下文写入数据库。
-- -----------------------------------------------------------------------------

CREATE TABLE agent_node_record
(
    id             BIGSERIAL PRIMARY KEY,
    task_id        BIGINT      NOT NULL REFERENCES research_task(id),
    agent_type     VARCHAR(64) NOT NULL,
    node_name      VARCHAR(128),
    status         VARCHAR(20) NOT NULL DEFAULT 'RUNNING',
    input_summary  TEXT,
    output_summary TEXT,
    retry_count    INTEGER     NOT NULL DEFAULT 0,
    duration_ms    BIGINT,
    token_usage    JSONB       NOT NULL DEFAULT '{}'::jsonb,
    error_message  TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at    TIMESTAMPTZ,
    CONSTRAINT chk_agent_node_status CHECK (status IN ('RUNNING', 'RETRYING', 'SUCCESS', 'FAILED', 'SKIPPED'))
);

CREATE INDEX idx_agent_node_record_task_agent
    ON agent_node_record (task_id, agent_type);

CREATE INDEX idx_agent_node_record_task_status
    ON agent_node_record (task_id, status);

COMMENT ON TABLE agent_node_record IS 'Agent 节点执行记录表';
COMMENT ON COLUMN agent_node_record.id IS '节点记录唯一 ID';
COMMENT ON COLUMN agent_node_record.task_id IS '所属任务 ID';
COMMENT ON COLUMN agent_node_record.agent_type IS 'Agent 类型，例如 PLANNING、RETRIEVAL、EVALUATION';
COMMENT ON COLUMN agent_node_record.node_name IS 'Graph 中的节点名称';
COMMENT ON COLUMN agent_node_record.status IS '节点执行状态：RUNNING、RETRYING、SUCCESS、FAILED、SKIPPED';
COMMENT ON COLUMN agent_node_record.input_summary IS '输入摘要，不保存完整上下文';
COMMENT ON COLUMN agent_node_record.output_summary IS '输出摘要，不保存完整模型输出';
COMMENT ON COLUMN agent_node_record.retry_count IS '该节点重试次数';
COMMENT ON COLUMN agent_node_record.duration_ms IS '执行耗时，单位毫秒';
COMMENT ON COLUMN agent_node_record.token_usage IS 'Token 消耗统计 JSON，例如 input_tokens、output_tokens、total_tokens、model';
COMMENT ON COLUMN agent_node_record.error_message IS '失败原因';
COMMENT ON COLUMN agent_node_record.created_at IS '记录创建时间';
COMMENT ON COLUMN agent_node_record.finished_at IS '节点结束时间';


-- -----------------------------------------------------------------------------
-- 4.2 工具调用日志表：tool_call_log
-- -----------------------------------------------------------------------------
-- 用途：
--   记录 Tool Service 对外工具、MCP 工具、PDF 解析和向量检索的调用情况。
--
-- 安全要求：
--   request_params 必须脱敏后写入，禁止保存用户 API Key、Cookie、Token。
-- -----------------------------------------------------------------------------

CREATE TABLE tool_call_log
(
    id               BIGSERIAL PRIMARY KEY,
    task_id          BIGINT       NOT NULL REFERENCES research_task(id),
    agent_node_id    BIGINT       REFERENCES agent_node_record(id),
    tool_name        VARCHAR(128) NOT NULL,
    request_params   JSONB        NOT NULL DEFAULT '{}'::jsonb,
    response_summary TEXT,
    status           VARCHAR(20)  NOT NULL DEFAULT 'SUCCESS',
    duration_ms      BIGINT,
    error_message    TEXT,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_tool_call_status CHECK (status IN ('SUCCESS', 'FAILED', 'TIMEOUT'))
);

CREATE INDEX idx_tool_call_log_task_tool
    ON tool_call_log (task_id, tool_name);

CREATE INDEX idx_tool_call_log_agent_node
    ON tool_call_log (agent_node_id);

COMMENT ON TABLE tool_call_log IS '外部工具调用日志表';
COMMENT ON COLUMN tool_call_log.id IS '工具调用日志唯一 ID';
COMMENT ON COLUMN tool_call_log.task_id IS '所属任务 ID';
COMMENT ON COLUMN tool_call_log.agent_node_id IS '关联的 Agent 节点记录 ID';
COMMENT ON COLUMN tool_call_log.tool_name IS '工具名称，例如 WEB_SEARCH、PDF_PARSER、PGVECTOR_SEARCH';
COMMENT ON COLUMN tool_call_log.request_params IS '脱敏后的请求参数 JSON';
COMMENT ON COLUMN tool_call_log.response_summary IS '响应摘要，不保存完整响应体';
COMMENT ON COLUMN tool_call_log.status IS '调用状态：SUCCESS 成功，FAILED 失败，TIMEOUT 超时';
COMMENT ON COLUMN tool_call_log.duration_ms IS '调用耗时，单位毫秒';
COMMENT ON COLUMN tool_call_log.error_message IS '错误信息';
COMMENT ON COLUMN tool_call_log.created_at IS '记录创建时间';


-- =============================================================================
-- 5. 报告、证据与导出
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 5.1 调研报告表：research_report
-- -----------------------------------------------------------------------------
-- 用途：
--   保存调研任务生成的 Markdown 报告正文。
--
-- 设计要点：
--   - 同一任务允许多个版本。
--   - content_md 是报告主内容，导出服务基于该内容生成 MD/TXT/DOCX/PDF。
-- -----------------------------------------------------------------------------

CREATE TABLE research_report
(
    id         BIGSERIAL PRIMARY KEY,
    task_id    BIGINT      NOT NULL REFERENCES research_task(id),
    topic_id   BIGINT      NOT NULL REFERENCES research_topic(id),
    title      VARCHAR(255),
    version    INTEGER     NOT NULL DEFAULT 1,
    content_md TEXT        NOT NULL,
    status     VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_research_report_status CHECK (status IN ('DRAFT', 'COMPLETED', 'ARCHIVED'))
);

CREATE UNIQUE INDEX uk_research_report_task_version
    ON research_report (task_id, version);

CREATE INDEX idx_research_report_topic_version
    ON research_report (topic_id, version);

COMMENT ON TABLE research_report IS '调研报告主表';
COMMENT ON COLUMN research_report.id IS '报告唯一 ID';
COMMENT ON COLUMN research_report.task_id IS '生成该报告的任务 ID';
COMMENT ON COLUMN research_report.topic_id IS '报告所属专题 ID';
COMMENT ON COLUMN research_report.title IS '报告标题';
COMMENT ON COLUMN research_report.version IS '报告版本号，同一任务内唯一';
COMMENT ON COLUMN research_report.content_md IS 'Markdown 格式报告正文';
COMMENT ON COLUMN research_report.status IS '报告状态：DRAFT 草稿，COMPLETED 完成，ARCHIVED 归档';
COMMENT ON COLUMN research_report.created_at IS '记录创建时间';
COMMENT ON COLUMN research_report.updated_at IS '记录最后更新时间';


-- -----------------------------------------------------------------------------
-- 5.2 证据引用表：evidence_ref
-- -----------------------------------------------------------------------------
-- 用途：
--   保存报告中的结论与原始资料片段之间的绑定关系。
--
-- 设计要点：
--   - evidence_no 用于报告中显示类似 [E-001] 的引用编号。
--   - material_id / chunk_id 指向来源资料和具体分片。
--   - verification_status 表示证据校验状态。
-- -----------------------------------------------------------------------------

CREATE TABLE evidence_ref
(
    id                  BIGSERIAL PRIMARY KEY,
    evidence_no         VARCHAR(32),
    task_id             BIGINT       NOT NULL REFERENCES research_task(id),
    report_id           BIGINT       REFERENCES research_report(id),
    material_id         BIGINT       NOT NULL REFERENCES source_material(id),
    chunk_id            BIGINT       REFERENCES document_chunk(id),
    statement           TEXT,
    quote               TEXT,
    page_no             INTEGER,
    url_anchor          TEXT,
    score               NUMERIC(5, 4),
    used_by_agent       VARCHAR(64),
    verification_status VARCHAR(20)  NOT NULL DEFAULT 'UNVERIFIED',
    metadata            JSONB        NOT NULL DEFAULT '{}'::jsonb,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_evidence_status CHECK (verification_status IN ('UNVERIFIED', 'PASSED', 'DOUBT')),
    CONSTRAINT chk_evidence_score CHECK (
        score IS NULL OR (score >= 0 AND score <= 1)
        )
);

CREATE UNIQUE INDEX uk_evidence_ref_report_evidence_no
    ON evidence_ref (report_id, evidence_no)
    WHERE report_id IS NOT NULL AND evidence_no IS NOT NULL;

CREATE INDEX idx_evidence_ref_report_material
    ON evidence_ref (report_id, material_id);

CREATE INDEX idx_evidence_ref_report_status
    ON evidence_ref (report_id, verification_status);

CREATE INDEX idx_evidence_ref_task
    ON evidence_ref (task_id);

COMMENT ON TABLE evidence_ref IS '报告证据引用表：用于报告结论溯源';
COMMENT ON COLUMN evidence_ref.id IS '证据记录唯一 ID';
COMMENT ON COLUMN evidence_ref.evidence_no IS '证据编号，例如 E-001；同一报告内唯一';
COMMENT ON COLUMN evidence_ref.task_id IS '所属任务 ID';
COMMENT ON COLUMN evidence_ref.report_id IS '引用该证据的报告 ID，可为空';
COMMENT ON COLUMN evidence_ref.material_id IS '来源资料 ID';
COMMENT ON COLUMN evidence_ref.chunk_id IS '来源文档分片 ID';
COMMENT ON COLUMN evidence_ref.statement IS '报告中使用该证据的表述';
COMMENT ON COLUMN evidence_ref.quote IS '来自资料的原文摘录';
COMMENT ON COLUMN evidence_ref.page_no IS 'PDF 页码定位';
COMMENT ON COLUMN evidence_ref.url_anchor IS '网页锚点或 URL 定位';
COMMENT ON COLUMN evidence_ref.score IS '证据强度评分，范围 0 到 1';
COMMENT ON COLUMN evidence_ref.used_by_agent IS '使用该证据的 Agent 类型';
COMMENT ON COLUMN evidence_ref.verification_status IS '证据校验状态：UNVERIFIED 未校验，PASSED 通过，DOUBT 存疑';
COMMENT ON COLUMN evidence_ref.metadata IS '证据附加元数据 JSON';
COMMENT ON COLUMN evidence_ref.created_at IS '记录创建时间';


-- -----------------------------------------------------------------------------
-- 5.3 报告快照表：report_snapshot
-- -----------------------------------------------------------------------------
-- 用途：
--   保存报告的历史版本快照，便于回溯。
-- -----------------------------------------------------------------------------

CREATE TABLE report_snapshot
(
    id         BIGSERIAL PRIMARY KEY,
    report_id  BIGINT      NOT NULL REFERENCES research_report(id),
    version    INTEGER     NOT NULL,
    content_md TEXT        NOT NULL,
    note       TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX uk_report_snapshot_report_version
    ON report_snapshot (report_id, version);

COMMENT ON TABLE report_snapshot IS '报告历史快照表';
COMMENT ON COLUMN report_snapshot.id IS '快照唯一 ID';
COMMENT ON COLUMN report_snapshot.report_id IS '所属报告 ID';
COMMENT ON COLUMN report_snapshot.version IS '快照版本号';
COMMENT ON COLUMN report_snapshot.content_md IS '快照中的 Markdown 正文';
COMMENT ON COLUMN report_snapshot.note IS '快照备注';
COMMENT ON COLUMN report_snapshot.created_at IS '记录创建时间';


-- -----------------------------------------------------------------------------
-- 5.4 导出任务表：export_task
-- -----------------------------------------------------------------------------
-- 用途：
--   保存用户触发的报告导出任务。
--
-- 格式说明：
--   MD    Markdown
--   TXT   纯文本
--   DOCX  Word 文档
--   PDF   PDF 文件，默认格式
-- -----------------------------------------------------------------------------

CREATE TABLE export_task
(
    id            BIGSERIAL PRIMARY KEY,
    report_id     BIGINT      NOT NULL REFERENCES research_report(id),
    format        VARCHAR(10) NOT NULL DEFAULT 'PDF',
    status        VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    file_name     VARCHAR(255),
    file_url      TEXT,
    error_message TEXT,
    requested_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at   TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_export_format CHECK (format IN ('MD', 'TXT', 'DOCX', 'PDF')),
    CONSTRAINT chk_export_status CHECK (status IN ('PENDING', 'PROCESSING', 'SUCCESS', 'FAILED'))
);

CREATE INDEX idx_export_task_report_status
    ON export_task (report_id, status);

CREATE INDEX idx_export_task_status_requested
    ON export_task (status, requested_at);

COMMENT ON TABLE export_task IS '报告导出任务表';
COMMENT ON COLUMN export_task.id IS '导出任务唯一 ID';
COMMENT ON COLUMN export_task.report_id IS '待导出的报告 ID';
COMMENT ON COLUMN export_task.format IS '导出格式：MD、TXT、DOCX、PDF';
COMMENT ON COLUMN export_task.status IS '导出状态：PENDING 排队，PROCESSING 生成中，SUCCESS 成功，FAILED 失败';
COMMENT ON COLUMN export_task.file_name IS '导出文件名';
COMMENT ON COLUMN export_task.file_url IS '导出文件在 MinIO 中的访问地址';
COMMENT ON COLUMN export_task.error_message IS '导出失败原因';
COMMENT ON COLUMN export_task.requested_at IS '用户请求导出时间';
COMMENT ON COLUMN export_task.finished_at IS '导出完成或失败时间';
COMMENT ON COLUMN export_task.created_at IS '记录创建时间';
COMMENT ON COLUMN export_task.updated_at IS '记录最后更新时间';


-- =============================================================================
-- 6. 审计、模板与异步事件
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 6.1 审计日志表：audit_log
-- -----------------------------------------------------------------------------
-- 用途：
--   记录用户登录、删除专题、导出报告等敏感操作。
-- -----------------------------------------------------------------------------

CREATE TABLE audit_log
(
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT REFERENCES user_account(id),
    action        VARCHAR(64) NOT NULL,
    resource_type VARCHAR(64),
    resource_id   VARCHAR(128),
    detail        JSONB       NOT NULL DEFAULT '{}'::jsonb,
    ip_address    INET,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_log_user_action
    ON audit_log (user_id, action);

CREATE INDEX idx_audit_log_user_created
    ON audit_log (user_id, created_at);

COMMENT ON TABLE audit_log IS '用户操作审计日志表';
COMMENT ON COLUMN audit_log.id IS '审计日志唯一 ID';
COMMENT ON COLUMN audit_log.user_id IS '操作用户 ID，系统内部操作可为空';
COMMENT ON COLUMN audit_log.action IS '操作类型，例如 LOGIN、DELETE_TOPIC、EXPORT_REPORT';
COMMENT ON COLUMN audit_log.resource_type IS '操作对象类型，例如 TOPIC、TASK、REPORT';
COMMENT ON COLUMN audit_log.resource_id IS '操作对象 ID';
COMMENT ON COLUMN audit_log.detail IS '操作详情 JSON，必须脱敏';
COMMENT ON COLUMN audit_log.ip_address IS '操作来源 IP';
COMMENT ON COLUMN audit_log.created_at IS '操作发生时间';


-- -----------------------------------------------------------------------------
-- 6.2 工作流模板表：workflow_template
-- -----------------------------------------------------------------------------
-- 用途：
--   保存可复用的 Agent Graph 流程定义。
--
-- 设计要点：
--   - definition_json 保存节点、边、条件分支和循环规则。
--   - name + version 唯一，方便后续做模板版本管理。
-- -----------------------------------------------------------------------------

CREATE TABLE workflow_template
(
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(128) NOT NULL,
    version         INTEGER      NOT NULL DEFAULT 1,
    description     TEXT,
    definition_json JSONB        NOT NULL,
    enabled         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX uk_workflow_template_name_version
    ON workflow_template (name, version);

ALTER TABLE research_task
    ADD CONSTRAINT fk_research_task_workflow_template
        FOREIGN KEY (workflow_template_id) REFERENCES workflow_template(id);

COMMENT ON TABLE workflow_template IS 'Agent 工作流模板表';
COMMENT ON COLUMN workflow_template.id IS '模板唯一 ID';
COMMENT ON COLUMN workflow_template.name IS '模板名称';
COMMENT ON COLUMN workflow_template.version IS '模板版本号';
COMMENT ON COLUMN workflow_template.description IS '模板说明';
COMMENT ON COLUMN workflow_template.definition_json IS '流程定义 JSON，包含节点、边和条件';
COMMENT ON COLUMN workflow_template.enabled IS '是否启用该模板';
COMMENT ON COLUMN workflow_template.created_at IS '记录创建时间';
COMMENT ON COLUMN workflow_template.updated_at IS '记录最后更新时间';


-- -----------------------------------------------------------------------------
-- 6.3 任务事件表：task_event
-- -----------------------------------------------------------------------------
-- 用途：
--   记录 RabbitMQ 任务事件、状态变更事件和执行结果事件。
--
-- 设计要点：
--   - event_type 表示事件类型，例如 TASK_CREATED、AGENT_NODE_COMPLETED。
--   - message_id 记录 RabbitMQ 消息 ID，便于排查消息丢失或重复消费。
--   - payload 保存脱敏后的事件载荷。
-- -----------------------------------------------------------------------------

CREATE TABLE task_event
(
    id            BIGSERIAL PRIMARY KEY,
    task_id       BIGINT      NOT NULL REFERENCES research_task(id),
    event_type    VARCHAR(64) NOT NULL,
    event_status  VARCHAR(32),
    message_id    VARCHAR(128),
    payload       JSONB       NOT NULL DEFAULT '{}'::jsonb,
    error_message TEXT,
    occurred_at   TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_task_event_task_type
    ON task_event (task_id, event_type);

CREATE INDEX idx_task_event_task_occurred
    ON task_event (task_id, occurred_at);

CREATE INDEX idx_task_event_message
    ON task_event (message_id);

COMMENT ON TABLE task_event IS '任务异步事件记录表';
COMMENT ON COLUMN task_event.id IS '事件记录唯一 ID';
COMMENT ON COLUMN task_event.task_id IS '所属任务 ID';
COMMENT ON COLUMN task_event.event_type IS '事件类型，例如 TASK_CREATED、TASK_STATUS_CHANGED';
COMMENT ON COLUMN task_event.event_status IS '事件处理状态';
COMMENT ON COLUMN task_event.message_id IS 'RabbitMQ 消息 ID';
COMMENT ON COLUMN task_event.payload IS '脱敏后的事件载荷 JSON';
COMMENT ON COLUMN task_event.error_message IS '事件处理失败原因';
COMMENT ON COLUMN task_event.occurred_at IS '事件发生时间';
COMMENT ON COLUMN task_event.created_at IS '记录创建时间';


-- =============================================================================
-- 7. 基础初始化数据
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 7.1 初始化资料来源提供方
-- -----------------------------------------------------------------------------
-- 说明：
--   这些是系统内置来源标识。
--   用户自己的 API Key 不放在这里，而是放在 user_credential 表中加密保存。
--   ON CONFLICT DO NOTHING 保证重复执行时不会插入重复数据。
-- -----------------------------------------------------------------------------

INSERT INTO source_provider (name, display_name, provider_type, auth_type, enabled)
VALUES
    ('CNKI', '知网', 'ACADEMIC', 'API_KEY', TRUE),
    ('WANFANG', '万方', 'ACADEMIC', 'API_KEY', TRUE),
    ('OPENALEX', 'OpenAlex', 'ACADEMIC', 'NONE', TRUE),
    ('CROSSREF', 'Crossref', 'ACADEMIC', 'NONE', TRUE),
    ('WEB_SEARCH', '网页搜索', 'WEB', 'API_KEY', TRUE),
    ('LOCAL_PDF', '本地 PDF', 'LOCAL', 'NONE', TRUE),
    ('DASHSCOPE', '阿里云百炼', 'AI', 'API_KEY', TRUE)
ON CONFLICT (name) DO NOTHING;

-- =============================================================================
-- 脚本结束
-- =============================================================================
