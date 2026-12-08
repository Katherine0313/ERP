package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 账户当前余额与期初加流水合计的差异。 */
@Data
public class FinanceAccountReconciliationVO {

    private Long accountId;
    private String accountName;
    private BigDecimal balance;
    private BigDecimal calculatedBalance;
    private BigDecimal difference;
}
