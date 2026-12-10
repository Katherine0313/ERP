package com.erp.dto;

import lombok.Data;

import java.util.List;

/** 角色授权菜单入参：全量覆盖该角色的菜单。 */
@Data
public class SysRoleMenuSaveDTO {

    /** 勾选的菜单 id（含按钮） */
    private List<Long> menuIds;
}
