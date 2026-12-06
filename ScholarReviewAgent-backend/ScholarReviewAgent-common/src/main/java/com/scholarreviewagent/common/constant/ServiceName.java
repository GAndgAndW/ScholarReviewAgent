package com.scholarreviewagent.common.constant;

/**
 * 微服务名称常量。
 *
 * <p>统一维护 Nacos 注册发现、Feign 调用和网关路由使用的服务名，避免字符串散落。</p>
 */
public final class ServiceName {

    /** API 网关服务名。 */
    public static final String GATEWAY = "ScholarReviewAgent-gateway";

    /** 编排调度服务名。 */
    public static final String ORCHESTRATOR = "ScholarReviewAgent-orchestrator";

    /** 多 Agent 执行服务名。 */
    public static final String AGENT_WORKER = "ScholarReviewAgent-agent-worker";

    /** 工具服务名，负责检索、PDF 解析、MCP 工具网关与 RAG 工具。 */
    public static final String TOOL_SERVICE = "ScholarReviewAgent-tool-service";

    /** 数据服务名，负责专题、任务、资料、日志与报告持久化。 */
    public static final String DATA_SERVICE = "ScholarReviewAgent-data-service";

    /** 导出服务名，负责按用户指定格式生成报告文件。 */
    public static final String EXPORT_SERVICE = "ScholarReviewAgent-export-service";

    /**
     * 私有构造方法，防止工具类被实例化。
     */
    private ServiceName() {
    }
}
