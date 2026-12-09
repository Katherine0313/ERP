package com.erp.dto;

import lombok.Data;

import java.time.LocalDateTime;

/** 应收查询条件。 */
@Data
public class FinanceReceivableQueryDTO {

    private Long customerId;
    private String sourceNo;
    private String receivableStatus;
    private LocalDateTime bizDateStart;
    private LocalDateTime bizDateEnd;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
