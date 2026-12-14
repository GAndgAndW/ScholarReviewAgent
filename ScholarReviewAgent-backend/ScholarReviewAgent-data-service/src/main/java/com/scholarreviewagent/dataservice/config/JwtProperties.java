package com.scholarreviewagent.dataservice.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 配置属性。
 *
 * <p>对应配置项 security.jwt.secret 与 security.jwt.expiration-seconds。</p>
 */
@Data
@ConfigurationProperties(prefix = "security.jwt")
public class JwtProperties {

    /** JWT 签名密钥。 */
    private String secret;

    /** Token 有效期，单位秒。 */
    private long expirationSeconds = 86400;
}
