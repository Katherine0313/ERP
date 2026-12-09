package com.erp.dto;

import lombok.Data;

/** 收支类别查询条件。 */
@Data
public class FinanceInoutItemQueryDTO {

    private String keyword;
    private String direction;
    private String status;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
