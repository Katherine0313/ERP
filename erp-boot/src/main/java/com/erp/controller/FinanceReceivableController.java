package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.FinanceReceivableQueryDTO;
import com.erp.service.FinanceReceivableService;
import com.erp.vo.CustomerFinanceStatementVO;
import com.erp.vo.FinanceReceivableDetailVO;
import com.erp.vo.FinanceReceivableVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "财务应收管理")
@RestController
@RequestMapping("/api/admin/finance/receivables")
public class FinanceReceivableController {

    @Resource
    private FinanceReceivableService financeReceivableService;

    @GetMapping("/page")
    @Operation(summary = "分页查询销售应收")
    public Result<PageResult<FinanceReceivableVO>> page(FinanceReceivableQueryDTO query) {
        return Result.success(financeReceivableService.page(query));
    }

    @GetMapping("/open")
    @Operation(summary = "查询可核销应收")
    public Result<List<FinanceReceivableVO>> open(@RequestParam Long customerId,
                                                  @RequestParam String balanceSign) {
        return Result.success(financeReceivableService.open(customerId, balanceSign));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询销售应收详情")
    public Result<FinanceReceivableDetailVO> detail(@PathVariable Long id) {
        return Result.success(financeReceivableService.detail(id));
    }

    @GetMapping("/customers/{customerId}/statement")
    @Operation(summary = "查询客户对账单")
    public Result<CustomerFinanceStatementVO> customerStatement(@PathVariable Long customerId,
                                                                @RequestParam(required = false) LocalDate dateStart,
                                                                @RequestParam(required = false) LocalDate dateEnd) {
        return Result.success(financeReceivableService.customerStatement(customerId, dateStart, dateEnd));
    }
}
