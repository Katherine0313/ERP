package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;

/** 资金单账户分录。 */
@Data
public class FinanceBillEntry {

    private Long id;
    private Long billId;
    private Long accountId;
    private String direction;
    private BigDecimal amount;
    private String remark;
    private String deleteFlag;
    private String deletedToken;
}
