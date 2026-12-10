package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理员账号，对应 admin 表。
 *
 * <p>这张表同时是「用户管理」的用户表：登录、单据操作人、JWT 主体都指向它。
 * 一期系统管理只做字段扩展，不新建 sys_user，避免出现两套账号体系。
 */
@Data
public class Admin {

    /** 主键 */
    private Long id;

    /** 租户 id；当前单租户恒为 0 */
    private Long tenantId;

    /** 所属部门 id，对应 sys_dept.id */
    private Long deptId;

    /** 登录账号 */
    private String username;

    /** 密码，明文存储，不做加密（业务要求） */
    private String password;

    /** 姓名 */
    private String name;

    /** 手机号 */
    private String phone;

    /** 邮箱 */
    private String email;

    /** 企业名称 */
    private String enterpriseName;

    /** 头像 URL */
    private String adminAvatar;

    /** 状态：1=正常 0=停用 */
    private Integer status;

    /** 是否允许零售改价：1=允许 0=不允许 */
    private Integer canModifyPrice;

    /** 备注 */
    private String remark;

    /** 最后登录时间 */
    private LocalDateTime lastLoginTime;

    /** 最后登录 IP */
    private String lastLoginIp;

    /** 软删除：'0'=正常 '1'=已删除 */
    private String deleteFlag;

    /** 软删令牌，删除时写入 UUID32 释放唯一键原值 */
    private String deletedToken;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
