package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理员账号，对应 admin 表。
 */
@Data
public class Admin {

    /** 主键 */
    private Long id;

    /** 登录账号 */
    private String username;

    /** 密码，明文存储，不做加密（业务要求） */
    private String password;

    /** 姓名 */
    private String name;

    /** 手机号 */
    private String phone;

    /** 企业名称 */
    private String enterpriseName;

    /** 头像 URL */
    private String adminAvatar;

    /** 状态：1=正常 0=停用 */
    private Integer status;

    /** 是否允许零售改价：1=允许 0=不允许 */
    private Integer canModifyPrice;

    /** 软删除：0=正常 1=已删除 */
    private Integer delFlag;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
