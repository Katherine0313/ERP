package com.erp.vo;

import lombok.Data;

import java.util.List;

/** 角色授权菜单：全量菜单树 + 该角色已勾选的菜单 id。 */
@Data
public class SysRoleMenuVO {

    /** 全量菜单树（含按钮） */
    private List<SysMenuVO> menus;

    /** 已勾选的菜单 id */
    private List<Long> checkedIds;
}
