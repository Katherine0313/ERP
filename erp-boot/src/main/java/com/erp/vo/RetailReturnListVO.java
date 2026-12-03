package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 零售退货单列表行。 */
@Data
public class RetailReturnListVO {

    private Long id;
    private String returnNo;
    private String sourceOrderNo;
    private LocalDateTime bizDate;
    private Long salerId;
    private String salerName;
    private String refundMethod;
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal refundAmount;
    private String status;
    private LocalDateTime refundTime;
    private LocalDateTime auditTime;
    private String remark;
    private LocalDateTime createTime;
}
