package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 零售单列表行。 */
@Data
public class RetailOrderListVO {

    private Long id;
    private String orderNo;
    private LocalDateTime bizDate;
    private Long salerId;
    private String salerName;
    private Long customerId;
    private String customerName;
    /** 订单渠道：固定 POS */
    private String channel;
    private String payMethod;
    private String transactionNo;
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal receivableAmount;
    private BigDecimal paidAmount;
    private BigDecimal changeAmount;
    private String status;
    private LocalDateTime auditTime;
    private String remark;
    private LocalDateTime createTime;
}
