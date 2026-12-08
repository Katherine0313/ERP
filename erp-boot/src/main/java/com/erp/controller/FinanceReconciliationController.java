package com.erp.controller;

import com.erp.common.result.Result;
import com.erp.service.FinanceReconciliationService;
import com.erp.vo.FinanceAccountReconciliationVO;
import com.erp.vo.FinanceReceivableReconciliationVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "财务管理-对账", description = "账户余额和销售应收一致性检查")
@RestController
@RequestMapping("/api/admin/finance/reconciliation")
public class FinanceReconciliationController {

    @Resource
    private FinanceReconciliationService financeReconciliationService;

    @Operation(summary = "检查账户余额差异")
    @GetMapping("/accounts")
    public Result<List<FinanceAccountReconciliationVO>> accounts() {
        return Result.success(financeReconciliationService.accounts());
    }

    @Operation(summary = "检查销售应收差异")
    @GetMapping("/receivables")
    public Result<List<FinanceReceivableReconciliationVO>> receivables() {
        return Result.success(financeReconciliationService.receivables());
    }
}
