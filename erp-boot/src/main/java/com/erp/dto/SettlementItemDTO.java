package com.erp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 核销明细入参。 */
@Data
public class SettlementItemDTO {

    @NotNull(message = "应收单不能为空")
    private Long receivableId;

    @NotNull(message = "核销金额不能为空")
    @DecimalMin(value = "0.01", message = "核销金额必须大于0")
    private BigDecimal amount;
}
