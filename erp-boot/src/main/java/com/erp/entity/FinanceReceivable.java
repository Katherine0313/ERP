package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 销售应收。 */
@Data
public class FinanceReceivable {

    private Long id;
    private Long customerId;
    private String sourceType;
    private Long sourceId;
    private String sourceNo;
    private String dataOrigin;
    private BigDecimal orderAmount;
    private BigDecimal returnAmount;
    private BigDecimal receivedAmount;
    private BigDecimal refundAmount;
    private String receivableStatus;
    private Integer version;
    private Long createdBy;
    private LocalDateTime createTime;
    private Long updatedBy;
    private LocalDateTime updateTime;
}
