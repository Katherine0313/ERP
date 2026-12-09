package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 客户对账明细行。 */
@Data
public class CustomerFinanceStatementRecordVO {

    private LocalDateTime bizDate;
    private String eventType;
    private String sourceNo;
    private BigDecimal orderAmount;
    private BigDecimal returnAmount;
    private BigDecimal receivedAmount;
    private BigDecimal refundAmount;
    private BigDecimal advanceAmount;
    private BigDecimal balance;
    private String remark;
}
