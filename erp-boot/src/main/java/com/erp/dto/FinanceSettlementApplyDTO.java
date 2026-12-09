package com.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/** 手工补核销入参。 */
@Data
public class FinanceSettlementApplyDTO {

    @NotNull(message = "资金单不能为空")
    private Long billId;

    @Valid
    @NotEmpty(message = "核销明细不能为空")
    private List<SettlementItemDTO> settlements;
}
