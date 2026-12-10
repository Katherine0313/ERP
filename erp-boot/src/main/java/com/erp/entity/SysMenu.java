package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 菜单与权限点，对应 sys_menu。
 *
 * <p>menu_type：M 目录 / C 菜单 / F 按钮。按钮是独立行，perms 即接口权限串。
 */
@Data
public class SysMenu {

    private Long id;

    private Long tenantId;

    /** 上级菜单 id，0 表示根 */
    private Long parentId;

    /** 菜单名称 */
    private String menuName;

    /** 类型：M 目录 C 菜单 F 按钮 */
    private String menuType;

    /** 权限串，如 system:user:list */
    private String perms;

    /** 前端路由路径 */
    private String path;

    /** 前端组件路径 */
    private String component;

    /** 图标名 */
    private String icon;

    private Integer sort;

    /** 是否在侧边栏显示：1 显示 0 隐藏 */
    private Integer visible;

    /** 状态：1 正常 0 停用 */
    private Integer status;

    private String remark;

    private String deleteFlag;

    private String deletedToken;

    private Long createdBy;

    private Long updatedBy;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
