package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 账户列表/详情行。 */
@Data
public class FinanceAccountListVO {

    private Long id;
    private String accountName;
    private String accountType;
    private BigDecimal openingAmount;
    private BigDecimal balance;
    private String status;
    private String remark;
    private LocalDateTime latestFlowTime;
}
