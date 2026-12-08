package com.erp.service;

import com.erp.vo.FinanceAccountReconciliationVO;
import com.erp.vo.FinanceReceivableReconciliationVO;

import java.util.List;

public interface FinanceReconciliationService {

    List<FinanceAccountReconciliationVO> accounts();

    List<FinanceReceivableReconciliationVO> receivables();
}
