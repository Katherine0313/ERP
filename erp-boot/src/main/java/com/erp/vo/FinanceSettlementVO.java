package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 核销详情行。 */
@Data
public class FinanceSettlementVO {

    private Long id;
    private String settlementNo;
    private Long billId;
    private String billNo;
    private Long receivableId;
    private String receivableSourceNo;
    private Long customerId;
    private String settleType;
    private String action;
    private BigDecimal amount;
    private Long originalSettlementId;
    private LocalDateTime bizDate;
    private String remark;
    private LocalDateTime createTime;
}
