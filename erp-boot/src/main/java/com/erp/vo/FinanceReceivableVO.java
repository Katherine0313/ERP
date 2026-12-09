package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 应收列表/开放核销行。 */
@Data
public class FinanceReceivableVO {

    private Long id;
    private Long customerId;
    private String customerName;
    private String sourceType;
    private Long sourceId;
    private String sourceNo;
    private String dataOrigin;
    private String receivableStatus;
    private BigDecimal orderAmount;
    private BigDecimal returnAmount;
    private BigDecimal receivedAmount;
    private BigDecimal refundAmount;
    private BigDecimal balance;
    private LocalDateTime bizDate;
}
