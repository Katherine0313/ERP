package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 应收对账差异行。 */
@Data
public class FinanceReceivableReconciliationVO {

    private Long id;
    private String sourceType;
    private Long sourceId;
    private String sourceNo;
    private BigDecimal orderAmount;
    private BigDecimal returnAmount;
    private BigDecimal receivedAmount;
    private BigDecimal refundAmount;
    private BigDecimal balance;
    private BigDecimal settlementReceivedAmount;
    private BigDecimal settlementRefundAmount;
}
