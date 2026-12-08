package com.erp.dto;

import jakarta.validation.Valid;
import lombok.Data;

import java.util.List;

/** 资金单审核及可选应收核销入参。 */
@Data
public class FinanceBillAuditDTO {

    @Valid
    private List<SettlementItemDTO> settlements;
}
