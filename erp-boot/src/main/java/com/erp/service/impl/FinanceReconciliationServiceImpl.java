package com.erp.service.impl;

import com.erp.mapper.FinanceAccountFlowMapper;
import com.erp.service.FinanceReceivableService;
import com.erp.service.FinanceReconciliationService;
import com.erp.vo.FinanceAccountReconciliationVO;
import com.erp.vo.FinanceReceivableReconciliationVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FinanceReconciliationServiceImpl implements FinanceReconciliationService {

    @Resource
    private FinanceAccountFlowMapper financeAccountFlowMapper;
    @Resource
    private FinanceReceivableService financeReceivableService;

    @Override
    public List<FinanceAccountReconciliationVO> accounts() {
        return financeAccountFlowMapper.selectAccountDiscrepancies();
    }

    @Override
    public List<FinanceReceivableReconciliationVO> receivables() {
        return financeReceivableService.reconcile();
    }
}
