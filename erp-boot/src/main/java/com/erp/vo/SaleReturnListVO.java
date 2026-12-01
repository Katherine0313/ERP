package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 销售退货列表行。 */
@Data
public class SaleReturnListVO {

    private Long id;
    private String returnNo;
    private Long sourceOrderId;
    private String sourceOrderNo;
    private String sourceType;
    private String sourceRefundNo;
    private String sourceRefundTradeNo;
    private Long customerId;
    private String customerName;
    private Long salerId;
    private String salerName;
    private LocalDateTime bizDate;
    private String status;
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private BigDecimal taxAmount;
    private BigDecimal totalTaxAmount;
    private BigDecimal discountAmount;
    private BigDecimal feeAmount;
    private BigDecimal finalAmount;
    private String remark;
    private LocalDateTime createTime;
}
