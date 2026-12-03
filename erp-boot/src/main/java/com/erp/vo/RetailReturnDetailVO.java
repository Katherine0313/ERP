package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 零售退货单详情。 */
@Data
public class RetailReturnDetailVO {

    private Long id;
    private String returnNo;
    private Long sourceOrderId;
    private String sourceOrderNo;
    private String sourceType;
    private LocalDateTime bizDate;
    private Long depotId;
    private Long memberId;
    private String memberName;
    private Long salerId;
    private String salerName;
    private String refundMethod;
    private String refundNo;
    private BigDecimal refundAmount;
    private LocalDateTime refundTime;
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal costAmount;
    private String status;
    private Long auditBy;
    private LocalDateTime auditTime;
    private String remark;
    private String clientRequestId;
    private LocalDateTime createTime;
    private List<RetailReturnItemVO> items;
}
