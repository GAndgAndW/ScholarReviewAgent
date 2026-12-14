package com.scholarreviewagent.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * 网关服务启动类
 *
 * <p>负责统一入口、路由转发、鉴权过滤、限流熔断与服务发现</p>
 */
@EnableDiscoveryClient
@SpringBootApplication
public class GatewayApplication {

    /**
     * 启动网关服务
     *
     * @param args Spring Boot 启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
