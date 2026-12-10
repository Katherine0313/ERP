package com.erp.dto;

import lombok.Data;

/** 部门查询条件（树形，不分页）。 */
@Data
public class SysDeptQueryDTO {

    /** 部门名称 / 编码关键字 */
    private String keyword;

    /** 状态：1 正常 0 停用 */
    private Integer status;
}
