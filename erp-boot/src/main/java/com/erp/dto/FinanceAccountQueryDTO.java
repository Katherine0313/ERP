package com.erp.dto;

import lombok.Data;

/** 账户查询条件。 */
@Data
public class FinanceAccountQueryDTO {

    private String keyword;
    private String accountType;
    private String status;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
