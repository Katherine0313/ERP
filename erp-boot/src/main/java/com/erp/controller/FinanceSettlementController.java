package com.erp.controller;

import com.erp.common.result.Result;
import com.erp.dto.FinanceSettlementApplyDTO;
import com.erp.service.FinanceSettlementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "财务核销管理")
@RestController
@RequestMapping("/api/admin/finance/settlements")
public class FinanceSettlementController {

    @Resource
    private FinanceSettlementService financeSettlementService;

    @PostMapping("/apply")
    @Operation(summary = "对已审核收退款单补核销")
    public Result<Void> apply(@Valid @RequestBody FinanceSettlementApplyDTO dto) {
        financeSettlementService.apply(dto);
        return Result.success();
    }

    @PostMapping("/{id}/reverse")
    @Operation(summary = "取消核销")
    public Result<Void> reverse(@PathVariable Long id) {
        financeSettlementService.reverse(id);
        return Result.success();
    }
}
