package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 销售订单主表，对应 sales_order。 */
@Data
public class SaleOrder {

    private Long id;
    private String orderNo;
    private Long customerId;
    private String customerName;
    /** 订单渠道：MANUAL手工 / POS门店 / ECOMMERCE电商 */
    private String channel;
    /** 渠道侧单号；电商为平台订单号，手工为空 */
    private String channelOrderNo;
    private Long salerId;
    private String salerName;
    private LocalDateTime bizDate;
    /** 0草稿 1已审核 2已作废 */
    private String status;
    /** 0未执行 1部分执行 2全部执行 */
    private String executeStatus;
    /** 0未出库 3部分出库 2全部出库 */
    private String outStatus;
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private BigDecimal discountRate;
    private BigDecimal discountAmount;
    private BigDecimal taxAmount;
    private BigDecimal totalTaxAmount;
    private BigDecimal finalAmount;
    private BigDecimal receivedAmount;
    private BigDecimal depositAmount;
    private BigDecimal debtAmount;
    private String payType;
    private String remark;
    private String deleteFlag;
    private String deletedToken;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
