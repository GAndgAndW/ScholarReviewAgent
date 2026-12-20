package com.scholarreviewagent.common.id;

import lombok.Getter;

/**
 * 业务 ID 表级前缀枚举
 *
 * <p>统一维护每张表的 4 位数字前缀，禁止业务代码散写前缀字符串</p>
 */
@Getter
public enum IdPrefix {

    // 用户账号表
    USER_ACCOUNT("0001"),

    // 用户凭据表
    USER_CREDENTIAL("0002"),

    // 来源提供方表
    SOURCE_PROVIDER("0003"),

    // 工作流模板表
    WORKFLOW_TEMPLATE("0004"),

    // 调研专题表
    RESEARCH_TOPIC("0005"),

    // 调研任务表
    RESEARCH_TASK("0006"),

    // 调研计划表
    RESEARCH_PLAN("0007"),

    // 来源资料表
    SOURCE_MATERIAL("0008"),

    // 文档分片表
    DOCUMENT_CHUNK("0009"),

    // Agent 节点记录表
    AGENT_NODE_RECORD("0010"),

    // 工具调用日志表
    TOOL_CALL_LOG("0011"),

    // 研究报告表
    RESEARCH_REPORT("0012"),

    // 证据引用表
    EVIDENCE_REF("0013"),

    // 报告快照表
    REPORT_SNAPSHOT("0014"),

    // 导出任务表
    EXPORT_TASK("0015"),

    // 任务事件表
    TASK_EVENT("0016"),

    // 审计日志表
    AUDIT_LOG("0017");

    /** 4 位数字前缀 */
    private final String prefix;

    /**
     * 创建业务 ID 前缀枚举值
     *
     * @param prefix 4 位数字前缀
     */
    IdPrefix(String prefix) {
        this.prefix = prefix;
    }
}
