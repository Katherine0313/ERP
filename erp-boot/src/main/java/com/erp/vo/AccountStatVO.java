package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 账户统计行。 */
@Data
public class AccountStatVO {

    private Long accountId;
    private String accountName;
    private String accountType;
    private BigDecimal openingAmount;
    private BigDecimal inAmount;
    private BigDecimal outAmount;
    /** 期初 + 本期收入 - 本期支出 */
    private BigDecimal closingAmount;
    /** 账户当前账面余额 */
    private BigDecimal balance;
    /** 账面余额 - 期末余额，非 0 表示存在漏账 */
    private BigDecimal diffAmount;
    private Integer flowCount;
}
