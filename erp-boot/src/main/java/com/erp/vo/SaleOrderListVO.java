package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 销售订单列表行。 */
@Data
public class SaleOrderListVO {

    private Long id;
    private String orderNo;
    private Long customerId;
    private String customerName;
    /** 订单渠道：MANUAL手工 / POS门店 / ECOMMERCE电商 */
    private String channel;
    /** 渠道侧单号；电商为平台订单号 */
    private String channelOrderNo;
    private Long salerId;
    private String salerName;
    private LocalDateTime bizDate;
    private String status;
    private String executeStatus;
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private BigDecimal taxAmount;
    private BigDecimal totalTaxAmount;
    private BigDecimal finalAmount;
    private BigDecimal receivedAmount;
    private BigDecimal debtAmount;
    private String remark;
    private LocalDateTime createTime;
}
