package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 零售统计 - 按收款方式 / 退款方式。 */
@Data
public class RetailReportByPayVO {

    /** pay 段：收款方式；refund 段：退款方式 */
    private String method;
    /** 收款或退款金额 */
    private BigDecimal amount;
    /** 对应单数 */
    private Long count;
    /** 对应件数 */
    private BigDecimal qty;
}
