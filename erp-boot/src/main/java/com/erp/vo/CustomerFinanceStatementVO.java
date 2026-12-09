package com.erp.vo;

import lombok.Data;

import java.util.List;

/** 客户对账单。 */
@Data
public class CustomerFinanceStatementVO {

    private CustomerFinanceSummaryVO summary;
    private List<CustomerFinanceStatementRecordVO> records;
}
