package com.erp.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/** 账户资金流水分页查询条件。 */
@Data
public class FinanceFlowQueryDTO {

    private Long accountId;
    private String sourceType;
    private Long sourceId;
    private String direction;
    private String flowKind;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime occurredStart;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime occurredEnd;

    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
