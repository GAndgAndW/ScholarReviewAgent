package com.scholarreviewagent.gateway.filter;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scholarreviewagent.common.constant.AuthConstant;
import com.scholarreviewagent.common.constant.ErrorMessage.AuthErrorMessage;
import com.scholarreviewagent.common.exception.CommonErrorCode;
import com.scholarreviewagent.common.result.Result;
import com.scholarreviewagent.common.security.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;

/**
 * Gateway JWT 鉴权过滤器
 *
 * <p>负责校验 JWT、检查 Redis 黑名单，并把用户上下文写入内部请求头</p>
 */
@Component
public class JwtAuthWebFilter implements GlobalFilter, Ordered {

    // 不需要 JWT 校验的路径
    private static final List<String> WHITE_LIST = List.of(
            // 用户登录接口
            "/deep/research/auth/login",
            // 用户注册接口
            "/deep/research/auth/register",
            // Swagger UI 根入口
            "/swagger-ui",
            // Swagger UI 根入口斜杠形式
            "/swagger-ui/",
            // Swagger UI 页面
            "/swagger-ui/index.html",
            // OpenAPI JSON 文档地址
            "/v3/api-docs",
            // Swagger UI 静态资源目录
            "/webjars/",
            // Actuator 健康检查与监控端点
            "/actuator"
    );

    /** JWT Token 提供者 */
    private final JwtTokenProvider jwtTokenProvider;

    /** 响应式 Redis 模板 */
    private final ReactiveStringRedisTemplate reactiveStringRedisTemplate;

    /** JSON 序列化工具 */
    private final ObjectMapper objectMapper;

    /**
     * 创建 JWT 鉴权过滤器
     *
     * @param jwtTokenProvider           JWT Token 提供者
     * @param reactiveStringRedisTemplate 响应式 Redis 模板
     * @param objectMapper               JSON 序列化工具
     */
    public JwtAuthWebFilter(JwtTokenProvider jwtTokenProvider,
                            ReactiveStringRedisTemplate reactiveStringRedisTemplate,
                            ObjectMapper objectMapper) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.reactiveStringRedisTemplate = reactiveStringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 执行请求鉴权
     *
     * @param exchange 当前请求上下文
     * @param chain    网关过滤器链
     * @return 过滤结果
     */
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();

        if (isWhiteListed(path) || exchange.getRequest().getMethod() == HttpMethod.OPTIONS) {
            return chain.filter(exchange);
        }

        String token = resolveToken(exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION));
        if (StrUtil.isBlank(token)) {
            return unauthorized(exchange, AuthErrorMessage.TOKEN_INLEGAL_ERROR);
        }

        Claims claims;
        try {
            claims = jwtTokenProvider.parseClaims(token);
        } catch (ExpiredJwtException exception) {
            return unauthorized(exchange, AuthErrorMessage.TOKEN_EXPIRE_ERROR);
        } catch (JwtException | IllegalArgumentException exception) {
            return unauthorized(exchange, AuthErrorMessage.TOKEN_INLEGAL_ERROR);
        }

        String jti = claims.getId();
        if (StrUtil.isBlank(jti)) {
            return unauthorized(exchange, AuthErrorMessage.TOKEN_INLEGAL_ERROR);
        }

        String blacklistKey = AuthConstant.TOKEN_BLACKLIST_KEY_PREFIX.getValue() + jti;

        return reactiveStringRedisTemplate.hasKey(blacklistKey)
                .defaultIfEmpty(Boolean.FALSE)
                .flatMap(blacklisted -> {
                    if (Boolean.TRUE.equals(blacklisted)) {
                        return unauthorized(exchange, AuthErrorMessage.TOKEN_EXPIRE_ERROR);
                    }

                    ServerHttpRequest mutatedRequest = exchange.getRequest()
                            .mutate()
                            .headers(headers -> {
                                headers.remove(AuthConstant.HEADER_USER_ID.getValue());
                                headers.remove(AuthConstant.HEADER_USERNAME.getValue());
                                headers.remove(AuthConstant.HEADER_ROLES.getValue());
                                headers.remove(AuthConstant.HEADER_TOKEN_JTI.getValue());

                                headers.set(AuthConstant.HEADER_USER_ID.getValue(),
                                        String.valueOf(claims.get(JwtTokenProvider.CLAIM_USER_ID, String.class)));
                                headers.set(AuthConstant.HEADER_USERNAME.getValue(),
                                        String.valueOf(claims.get(JwtTokenProvider.CLAIM_USERNAME)));
                                headers.set(AuthConstant.HEADER_ROLES.getValue(), resolveRoles(claims));
                                headers.set(AuthConstant.HEADER_TOKEN_JTI.getValue(), jti);
                            })
                            .build();

                    return chain.filter(exchange.mutate().request(mutatedRequest).build());
                });
    }

    /**
     * 判断路径是否在白名单中
     *
     * @param path 请求路径
     * @return 是否免鉴权
     */
    private boolean isWhiteListed(String path) {
        return WHITE_LIST.stream().anyMatch(path::startsWith);
    }

    /**
     * 从 Authorization 请求头中提取 Token
     *
     * @param authorization Authorization 请求头
     * @return Token 字符串
     */
    private String resolveToken(String authorization) {
        if (StrUtil.isBlank(authorization)
                || !StrUtil.startWithIgnoreCase(authorization, AuthConstant.BEARER_PREFIX.getValue())) {
            return null;
        }
        return StrUtil.trim(authorization.substring(AuthConstant.BEARER_PREFIX.getValue().length()));
    }

    /**
     * 解析用户角色 Claim
     *
     * @param claims JWT Claims
     * @return 逗号分隔的角色字符串
     */
    private String resolveRoles(Claims claims) {
        Object roles = claims.get(JwtTokenProvider.CLAIM_ROLES);
        if (roles instanceof Collection<?> collection) {
            return CollUtil.join(collection, ",");
        }
        return String.valueOf(roles);
    }

    /**
     * 返回统一鉴权失败响应
     *
     * @param exchange      当前请求上下文
     * @param errorMessage  认证错误信息
     * @return 响应结果
     */
    private Mono<Void> unauthorized(ServerWebExchange exchange, AuthErrorMessage errorMessage) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        Result<Void> result = Result.fail(CommonErrorCode.UNAUTHORIZED.getCode(), errorMessage.getErrorMessage());

        byte[] body;
        try {
            body = objectMapper.writeValueAsBytes(result);
        } catch (JsonProcessingException exception) {
            return Mono.error(exception);
        }

        return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
    }

    /**
     * 获取过滤器执行顺序
     *
     * @return 执行顺序
     */
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
