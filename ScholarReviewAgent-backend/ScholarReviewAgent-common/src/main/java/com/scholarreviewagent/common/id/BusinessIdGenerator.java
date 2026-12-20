package com.scholarreviewagent.common.id;

import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.util.StrUtil;

import java.util.Date;

/**
 * 业务 ID 生成器
 *
 * <p>生成 23 位全数字字符串 ID，结构为 4 位表前缀加 19 位分布式序列</p>
 */
public class BusinessIdGenerator {

    // 业务 ID 总长度
    private static final int ID_LENGTH = 23;

    // 序列部分长度
    private static final int SEQUENCE_LENGTH = 19;

    /** Hutool 雪花算法生成器 */
    private final Snowflake snowflake;

    /**
     * 创建业务 ID 生成器
     *
     * @param datacenterId 数据中心 ID
     * @param workerId     机器 ID
     * @param epoch        自定义起始时间戳，单位毫秒
     */
    public BusinessIdGenerator(long datacenterId, long workerId, long epoch) {
        this.snowflake = new Snowflake(new Date(epoch), workerId, datacenterId, false);
    }

    /**
     * 生成指定表的业务 ID
     *
     * @param idPrefix 表级前缀枚举
     * @return 23 位全数字字符串 ID
     */
    public String nextId(IdPrefix idPrefix) {
        if (idPrefix == null) {
            throw new IllegalArgumentException("idPrefix must not be null");
        }

        String prefix = idPrefix.getPrefix();
        String sequence = StrUtil.padPre(String.valueOf(snowflake.nextId()), SEQUENCE_LENGTH, '0');
        String id = prefix + sequence;

        if (id.length() != ID_LENGTH || !StrUtil.isNumeric(id)) {
            throw new IllegalStateException("Generated id must be 23 digits");
        }

        return id;
    }
}
