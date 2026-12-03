package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 零售统计 - 按日趋势。 */
@Data
public class RetailReportTrendVO {

    private LocalDate date;
    private BigDecimal retailsAmount;
    private BigDecimal refundsAmount;
    /** 净额 = 零售 − 退货 */
    private BigDecimal netAmount;
    private BigDecimal retailsQty;
    private BigDecimal refundsQty;
    private BigDecimal netQty;
}
