package com.scholarreviewagent.dataservice.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户账号实体
 *
 * <p>对应数据库表 user_account，用于登录认证和用户资料查询</p>
 */
@Data
@TableName("user_account")
public class UserAccount {

    // 序列化版本号，用于跨 JVM 传输时保持对象版本兼容
    private static final long serialVersionUID = 1L;

    /** 用户唯一 ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户登录名 */
    @TableField("username")
    private String username;

    /** 用户显示名称 */
    @TableField("display_name")
    private String displayName;

    /** 用户密码哈希，禁止保存明文密码 */
    @TableField("password_hash")
    private String passwordHash;

    /** 用户邮箱 */
    @TableField("email")
    private String email;

    /** 用户角色 */
    @TableField("role")
    private String role;

    /** 用户状态 */
    @TableField("status")
    private String status;

    /** 用户更新时间 */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
