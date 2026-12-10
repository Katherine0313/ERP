package com.erp.dto;

import lombok.Data;

/** 字典类型分页查询条件。 */
@Data
public class SysDictTypeQueryDTO {

    private String keyword;

    private Integer status;

    private Integer pageNum = 1;

    private Integer pageSize = 20;
}
