package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 原零售单摘要，供退货开单时前端展示。 */
@Data
public class RetailReturnSourceOrderVO {

    private Long orderId;
    private String orderNo;
    private LocalDateTime bizDate;
    private Long salerId;
    private String salerName;
    private String payMethod;
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal receivableAmount;
    private BigDecimal paidAmount;
    /** 已审核退货实退合计 */
    private BigDecimal auditedRefundAmount;
    /** 可退金额上限 = paidAmount - auditedRefundAmount */
    private BigDecimal refundableAmount;
}
