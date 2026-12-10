package com.erp.vo;

import lombok.Data;

import java.util.List;

/**
 * 当前登录用户信息：用户基础信息 + 角色 + 权限串 + 可见菜单。
 *
 * <p>前端登录后用它渲染侧边栏（menus）与控制按钮（permissions）。
 */
@Data
public class CurrentUserVO {

    private Long id;

    private String username;

    private String name;

    private String phone;

    private String adminAvatar;

    private Long deptId;

    private String deptName;

    private Boolean canModifyPrice;

    /** 角色编码集合 */
    private List<String> roles;

    /** 权限串集合；超级管理员为 [*:*:*] */
    private List<String> permissions;

    /** 可见菜单树，只含 M 目录与 C 菜单 */
    private List<SysMenuVO> menus;
}
