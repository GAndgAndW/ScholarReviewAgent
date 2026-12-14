package com.scholarreviewagent.dataservice.service.impl;

import com.scholarreviewagent.common.constant.AuthConstant;
import com.scholarreviewagent.dataservice.service.TokenBlacklistService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Redis Token 黑名单服务实现
 *
 * <p>使用 Redis 保存已登出 Token 的 jti，过期时间随 Token 剩余有效期自动失效</p>
 */
@Service
@RequiredArgsConstructor
public class RedisTokenBlacklistServiceImpl implements TokenBlacklistService {

    /** Redis 字符串操作模板 */
    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 撤销指定 Token
     *
     * @param jti         Token 唯一标识
     * @param ttlSeconds  黑名单有效期，单位秒
     */
    @Override
    public void revoke(String jti, long ttlSeconds) {
        String key = AuthConstant.TOKEN_BLACKLIST_KEY_PREFIX.getValue() + jti;
        stringRedisTemplate.opsForValue().set(key, "1", Duration.ofSeconds(ttlSeconds));
    }
}
