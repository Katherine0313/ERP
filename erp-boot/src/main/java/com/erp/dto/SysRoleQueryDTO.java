package com.erp.dto;

import lombok.Data;

/** 角色分页查询条件。 */
@Data
public class SysRoleQueryDTO {

    /** 角色名称 / 编码关键字 */
    private String keyword;

    /** 状态：1 正常 0 停用 */
    private Integer status;

    private Integer pageNum = 1;

    private Integer pageSize = 20;
}
