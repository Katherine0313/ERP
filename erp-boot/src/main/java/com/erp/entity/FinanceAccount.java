package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 财务账户。 */
@Data
public class FinanceAccount {

    private Long id;
    private String accountName;
    private String accountType;
    private BigDecimal openingAmount;
    private BigDecimal balance;
    private String status;
    private String remark;
    private Integer version;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String deleteFlag;
    private String deletedToken;
}
