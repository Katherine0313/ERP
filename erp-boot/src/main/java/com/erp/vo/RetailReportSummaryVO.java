package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 零售统计汇总。 */
@Data
public class RetailReportSummaryVO {

    /** 零售额（实收 paid_amount 合计） */
    private BigDecimal retailsAmount;
    /** 零售件数 */
    private BigDecimal retailsQty;
    /** 零售单数 */
    private Long ordersCount;

    /** 退货额（实退 refund_amount 合计） */
    private BigDecimal refundsAmount;
    /** 退货件数 */
    private BigDecimal refundsQty;
    /** 退货单数 */
    private Long returnsCount;

    /** 净额 = 零售额 − 退货额 */
    private BigDecimal netAmount;
    /** 净件数 = 销售件数 − 退货件数 */
    private BigDecimal netQty;

    /** 客单价 = 净额 / 零售单数 */
    private BigDecimal avgOrderAmount;

    /** 应得参考值（应收口径，并列展示） */
    private BigDecimal retailsReceivable;
    private BigDecimal refundsExpect;
}
