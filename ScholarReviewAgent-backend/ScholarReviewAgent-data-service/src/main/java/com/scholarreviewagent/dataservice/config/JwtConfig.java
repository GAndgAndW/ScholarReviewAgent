package com.scholarreviewagent.dataservice.config;

import com.scholarreviewagent.common.security.JwtTokenProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * JWT Bean 配置类。
 *
 * <p>负责根据配置属性构建公共 JWT Token 提供者。</p>
 */
@Configuration
public class JwtConfig {

    /**
     * 构建 JWT Token 提供者。
     *
     * @param properties JWT 配置属性
     * @return JWT Token 提供者
     */
    @Bean
    public JwtTokenProvider jwtTokenProvider(JwtProperties properties) {
        return new JwtTokenProvider(properties.getSecret(), properties.getExpirationSeconds());
    }
}
