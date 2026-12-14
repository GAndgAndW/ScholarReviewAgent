package com.scholarreviewagent.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * JWT Token 提供者。
 *
 * <p>负责创建访问 Token 和解析 Token 中的 Claim，不依赖具体业务服务。</p>
 */
public class JwtTokenProvider {

    // 用户 ID Claim 名称。
    public static final String CLAIM_USER_ID = "userId";

    // 用户名 Claim 名称。
    public static final String CLAIM_USERNAME = "username";

    // 用户角色 Claim 名称。
    public static final String CLAIM_ROLES = "roles";

    // 最小密钥字节数，HS256 要求密钥至少 32 字节。
    private static final int MIN_SECRET_BYTES = 32;

    /** 签名密钥。 */
    private final Key signingKey;

    /** Token 有效期，单位秒。 */
    private final long expirationSeconds;

    /**
     * 创建 JWT Token 提供者。
     *
     * @param secret             JWT 签名密钥，长度至少 32 字节
     * @param expirationSeconds  Token 有效期，单位秒
     */
    public JwtTokenProvider(String secret, long expirationSeconds) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException("JWT secret must be at least 32 bytes");
        }
        if (expirationSeconds <= 0) {
            throw new IllegalArgumentException("JWT expirationSeconds must be positive");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationSeconds = expirationSeconds;
    }

    /**
     * 创建访问 Token。
     *
     * @param userId   用户 ID
     * @param username 用户登录名
     * @param roles    用户角色集合
     * @return 签发后的 JWT 字符串
     */
    public String createAccessToken(Long userId, String username, Collection<String> roles) {
        Date issuedAt = new Date();
        Date expiration = new Date(issuedAt.getTime() + expirationSeconds * 1000);

        Map<String, Object> claims = new HashMap<>();
        claims.put(CLAIM_USER_ID, userId);
        claims.put(CLAIM_USERNAME, username);
        claims.put(CLAIM_ROLES, roles);

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(String.valueOf(userId))
                .setIssuedAt(issuedAt)
                .setExpiration(expiration)
                .setId(UUID.randomUUID().toString())
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 解析 Token 中的 Claims。
     *
     * @param token JWT 字符串
     * @return Token 中的 Claims
     */
    public Claims parseClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * 获取 Token 有效期。
     *
     * @return 有效期，单位秒
     */
    public long getExpirationSeconds() {
        return expirationSeconds;
    }
}
