package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 应收详情。 */
@Data
public class FinanceReceivableDetailVO {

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
    private List<FinanceSettlementVO> settlements;
}
