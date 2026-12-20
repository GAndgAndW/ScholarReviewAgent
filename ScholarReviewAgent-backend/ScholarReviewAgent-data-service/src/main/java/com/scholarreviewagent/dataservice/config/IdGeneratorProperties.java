package com.scholarreviewagent.dataservice.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 业务 ID 生成器配置属性
 *
 * <p>对应配置项 application.id</p>
 */
@Data
@ConfigurationProperties(prefix = "application.id")
public class IdGeneratorProperties {

    /** 数据中心 ID */
    private long datacenterId = 1;

    /** 机器 ID */
    private long workerId = 1;

    /** 雪花算法起始时间戳，单位毫秒 */
    private long epoch = 1767225600000L;
}
