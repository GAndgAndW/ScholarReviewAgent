package com.scholarreviewagent.common.constant;

/**
 * 微服务名称枚举。
 *
 * <p>统一维护 Nacos 注册发现、Feign 调用和网关路由使用的服务名，避免字符串散落。</p>
 */
public enum ServiceName {

    // API 网关服务名。
    GATEWAY("ScholarReviewAgent-gateway"),

    // 编排调度服务名。
    ORCHESTRATOR("ScholarReviewAgent-orchestrator"),

    // 多 Agent 执行服务名。
    AGENT_WORKER("ScholarReviewAgent-agent-worker"),

    // 工具服务名，负责检索、PDF 解析、MCP 工具网关与 RAG 工具。
    TOOL_SERVICE("ScholarReviewAgent-tool-service"),

    // 数据服务名，负责专题、任务、资料、日志与报告持久化。
    DATA_SERVICE("ScholarReviewAgent-data-service"),

    // 导出服务名，负责按用户指定格式生成报告文件。
    EXPORT_SERVICE("ScholarReviewAgent-export-service");

    /** 服务名称。 */
    private final String serviceName;

    /**
     * 创建微服务名称枚举值。
     *
     * @param serviceName 服务名称
     */
    ServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    /**
     * 获取服务名称。
     *
     * @return 服务名称字符串
     */
    public String getServiceName() {
        return serviceName;
    }
}
