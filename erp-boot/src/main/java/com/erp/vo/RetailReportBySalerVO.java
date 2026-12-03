package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 零售统计 - 按收银员。 */
@Data
public class RetailReportBySalerVO {

    private Long salerId;
    private String salerName;
    private BigDecimal retailsAmount;
    private BigDecimal refundsAmount;
    private BigDecimal netAmount;
    private BigDecimal retailsQty;
    private BigDecimal refundsQty;
    private BigDecimal netQty;
    private Long ordersCount;
    private Long returnsCount;
}
