package com.scholarreviewagent.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Gateway JWT 配置属性
 *
 * <p>对应配置项 security jwt</p>
 */
@Data
@ConfigurationProperties(prefix = "security.jwt")
public class JwtProperties {

    /** JWT 签名密钥 */
    private String secret;

    /** Token 有效期，单位秒 */
    private long expirationSeconds = 86400;
}
