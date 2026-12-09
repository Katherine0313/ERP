package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 供应商对账单明细行。 */
@Data
public class SupplierStatementRecordVO {

    /** PURCHASE_IN / PURCHASE_RETURN */
    private String bizType;
    private Long bizId;
    private String bizNo;
    private LocalDateTime bizDate;
    private BigDecimal inAmount;
    private BigDecimal returnAmount;
    /** 付款金额，一期恒为 0 */
    private BigDecimal paidAmount;
    /** 逐行滚动余额 */
    private BigDecimal balance;
}
