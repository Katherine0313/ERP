package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 不可变账户资金流水。 */
@Data
public class FinanceAccountFlow {

    private Long id;
    private Long accountId;
    private Long billEntryId;
    private String sourceType;
    private Long sourceId;
    private String sourceNo;
    private String direction;
    private BigDecimal amount;
    private BigDecimal balanceBefore;
    private BigDecimal balanceAfter;
    private String flowKind;
    private Long reversedFlowId;
    private LocalDateTime occurredAt;
    private String remark;
    private Long createdBy;
    private LocalDateTime createTime;
}
