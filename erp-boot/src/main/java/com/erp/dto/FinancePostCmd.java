package com.erp.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 账户资金过账命令，仅供内部服务调用。 */
@Data
public class FinancePostCmd {

    private Long accountId;
    private Long billEntryId;
    private String sourceType;
    private Long sourceId;
    private String sourceNo;
    private String direction;
    private BigDecimal amount;
    private LocalDateTime occurredAt;
    private String remark;
    private Long operatorId;
}
