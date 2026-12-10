package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 角色菜单关联，对应 sys_role_menu。纯映射表，物理删除。 */
@Data
public class SysRoleMenu {

    private Long id;

    private Long roleId;

    private Long menuId;

    private LocalDateTime createTime;
}
