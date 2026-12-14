package com.scholarreviewagent.dataservice;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * 数据服务启动类。
 *
 * <p>负责专题、任务、资料、Agent 记录、日志、报告与向量等数据持久化能力。</p>
 */
@EnableDiscoveryClient
@SpringBootApplication
@MapperScan("com.scholarreviewagent.dataservice.mapper")
@ConfigurationPropertiesScan("com.scholarreviewagent.dataservice.config")
public class DataServiceApplication {

    /**
     * 启动数据服务。
     *
     * @param args Spring Boot 启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(DataServiceApplication.class, args);
    }
}
