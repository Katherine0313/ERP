package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 销售订单实际账户收退款明细。 */
@Data
public class SaleOrderPaymentVO {

    private Long billId;
    private String billNo;
    private LocalDateTime auditTime;
    private Long accountId;
    private String accountName;
    private String accountType;
    private String direction;
    private BigDecimal amount;
}
