package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.FinanceFlowQueryDTO;
import com.erp.service.FinanceLedgerService;
import com.erp.vo.FinanceAccountFlowVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "财务管理-账户流水", description = "不可变资金流水查询")
@RestController
@RequestMapping("/api/admin/finance/flows")
public class FinanceFlowController {

    @Resource
    private FinanceLedgerService financeLedgerService;

    @Operation(summary = "分页查询账户流水")
    @GetMapping("/page")
    public Result<PageResult<FinanceAccountFlowVO>> page(FinanceFlowQueryDTO query) {
        return Result.success(financeLedgerService.page(query));
    }
}
