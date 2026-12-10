package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 用户角色关联，对应 sys_user_role。纯映射表，物理删除。 */
@Data
public class SysUserRole {

    private Long id;

    /** 用户 id，对应 admin.id */
    private Long userId;

    /** 角色 id */
    private Long roleId;

    private LocalDateTime createTime;
}
