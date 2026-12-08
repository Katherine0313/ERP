package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 带账户信息的资金单分录。 */
@Data
public class FinanceBillEntryVO {

    private Long id;
    private Long billId;
    private Long accountId;
    private String accountName;
    private String accountType;
    private String direction;
    private BigDecimal amount;
    private String remark;
    private String deleteFlag;
    private String deletedToken;
}
