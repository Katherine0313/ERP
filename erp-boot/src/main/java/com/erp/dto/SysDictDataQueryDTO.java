package com.erp.dto;

import lombok.Data;

/** 字典项查询条件。 */
@Data
public class SysDictDataQueryDTO {

    /** 所属字典类型，必传 */
    private String dictType;

    private Integer pageNum = 1;

    private Integer pageSize = 100;
}
