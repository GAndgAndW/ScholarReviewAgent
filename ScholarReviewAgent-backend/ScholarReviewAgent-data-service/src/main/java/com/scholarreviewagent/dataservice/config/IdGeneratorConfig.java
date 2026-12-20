package com.scholarreviewagent.dataservice.config;

import com.scholarreviewagent.common.id.BusinessIdGenerator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 业务 ID 生成器配置
 *
 * <p>负责根据配置属性创建全局业务 ID 生成器 Bean</p>
 */
@Configuration
@EnableConfigurationProperties(IdGeneratorProperties.class)
public class IdGeneratorConfig {

    /**
     * 创建业务 ID 生成器
     *
     * @param properties 业务 ID 生成器配置属性
     * @return 业务 ID 生成器
     */
    @Bean
    public BusinessIdGenerator businessIdGenerator(IdGeneratorProperties properties) {
        return new BusinessIdGenerator(
                properties.getDatacenterId(),
                properties.getWorkerId(),
                properties.getEpoch());
    }
}
