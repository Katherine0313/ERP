package com.erp.dto;

import lombok.Data;

/** 租户分页查询条件。 */
@Data
public class SysTenantQueryDTO {

    private String keyword;

    private Integer status;

    private Integer pageNum = 1;

    private Integer pageSize = 20;
}
