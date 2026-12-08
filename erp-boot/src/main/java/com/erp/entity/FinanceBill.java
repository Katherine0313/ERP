package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 资金单主表。 */
@Data
public class FinanceBill {

    private Long id;
    private String billNo;
    private String billType;
    private LocalDateTime bizDate;
    private Long customerId;
    private Long inoutItemId;
    private BigDecimal totalAmount;
    private String status;
    private String sourceType;
    private Long sourceId;
    private String sourceKey;
    private String clientRequestId;
    private Long auditBy;
    private LocalDateTime auditTime;
    private Long reverseBy;
    private LocalDateTime reverseTime;
    private String remark;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String deleteFlag;
    private String deletedToken;
}
