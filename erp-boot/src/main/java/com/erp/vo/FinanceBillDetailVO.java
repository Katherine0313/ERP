package com.erp.vo;

import com.erp.entity.FinanceBill;
import com.erp.entity.FinanceSettlement;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 资金单、分录、流水和核销完整详情。 */
@Data
public class FinanceBillDetailVO {

    private FinanceBill bill;
    private List<FinanceBillEntryVO> entries;
    private List<FinanceAccountFlowVO> flows;
    private List<FinanceSettlement> settlements;
    private BigDecimal settledAmount;
    private BigDecimal unsettledAmount;
}
