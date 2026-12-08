package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 带账户及资金单信息的账户流水。 */
@Data
public class FinanceAccountFlowVO {

    private Long id;
    private Long accountId;
    private String accountName;
    private Long billEntryId;
    private Long billId;
    private String billNo;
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
