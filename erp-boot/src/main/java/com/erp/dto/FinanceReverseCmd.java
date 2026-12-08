package com.erp.dto;

import lombok.Data;

import java.time.LocalDateTime;

/** 原资金流水反向过账命令，仅供内部服务调用。 */
@Data
public class FinanceReverseCmd {

    private Long originalFlowId;
    private LocalDateTime occurredAt;
    private String remark;
    private Long operatorId;
}
