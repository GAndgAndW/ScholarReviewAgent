package com.scholarreviewagent.dataservice.service;

/**
 * Token 黑名单服务接口
 *
 * <p>负责将指定 Token 的唯一标识写入黑名单，并设置与 Token 剩余有效期一致的过期时间</p>
 */
public interface TokenBlacklistService {

    /**
     * 撤销指定 Token
     *
     * @param jti         Token 唯一标识
     * @param ttlSeconds  黑名单有效期，单位秒
     */
    void revoke(String jti, long ttlSeconds);
}
