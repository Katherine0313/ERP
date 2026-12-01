package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 销售退货单主表，对应 sales_return。 */
@Data
public class SaleReturn {

    private Long id;
    private String returnNo;
    private Long sourceOrderId;
    private String sourceOrderNo;
    /** MANUAL 手工 / ECOMMERCE 电商退款 */
    private String sourceType;
    /** 电商售后单号 afterSaleNo，幂等键；手工为空 */
    private String sourceRefundNo;
    /** 电商退款流水号 refundNo，仅展示 */
    private String sourceRefundTradeNo;
    private Long customerId;
    private String customerName;
    private Long salerId;
    private String salerName;
    private LocalDateTime bizDate;
    /** 0草稿 1已审核 2已作废 */
    private String status;
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private BigDecimal taxAmount;
    private BigDecimal totalTaxAmount;
    private BigDecimal discountAmount;
    private BigDecimal feeAmount;
    private BigDecimal finalAmount;
    private String remark;
    private Long auditBy;
    private LocalDateTime auditTime;
    private String deleteFlag;
    private String deletedToken;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
