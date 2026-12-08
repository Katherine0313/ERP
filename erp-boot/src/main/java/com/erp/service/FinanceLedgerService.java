package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.FinanceFlowQueryDTO;
import com.erp.dto.FinancePostCmd;
import com.erp.dto.FinanceReverseCmd;
import com.erp.entity.FinanceAccountFlow;
import com.erp.vo.FinanceAccountFlowVO;

/** 唯一账户余额变更入口。 */
public interface FinanceLedgerService {

    FinanceAccountFlow post(FinancePostCmd cmd);

    FinanceAccountFlow reverse(FinanceReverseCmd cmd);

    PageResult<FinanceAccountFlowVO> page(FinanceFlowQueryDTO query);
}
