package com.erp.dto;

import lombok.Data;

/** 菜单查询条件（树形，不分页）。 */
@Data
public class SysMenuQueryDTO {

    /** 菜单名称 / 权限串关键字 */
    private String keyword;

    /** 状态：1 正常 0 停用 */
    private Integer status;
}
