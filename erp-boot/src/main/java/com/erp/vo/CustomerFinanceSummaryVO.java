package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 客户财务汇总。 */
@Data
public class CustomerFinanceSummaryVO {

    private Long customerId;
    private String customerName;
    private BigDecimal receivableAmount;
    private BigDecimal refundDueAmount;
    private BigDecimal advanceAmount;
}
