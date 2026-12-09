package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 应收核销记录。 */
@Data
public class FinanceSettlement {

    private Long id;
    private String settlementNo;
    private Long billId;
    private Long receivableId;
    private Long customerId;
    private String settleType;
    private String action;
    private BigDecimal amount;
    private Long originalSettlementId;
    private LocalDateTime bizDate;
    private String remark;
    private Long createdBy;
    private LocalDateTime createTime;
}
