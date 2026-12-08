package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.FinanceBillAuditDTO;
import com.erp.dto.FinanceBillQueryDTO;
import com.erp.dto.FinanceBillSaveDTO;
import com.erp.service.FinanceBillService;
import com.erp.vo.FinanceBillDetailVO;
import com.erp.vo.FinanceBillListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "财务管理-资金单", description = "收款、退款、转账与其他收支")
@RestController
@RequestMapping("/api/admin/finance/bills")
public class FinanceBillController {

    @Resource
    private FinanceBillService financeBillService;

    @Operation(summary = "分页查询资金单")
    @GetMapping("/page")
    public Result<PageResult<FinanceBillListVO>> page(FinanceBillQueryDTO query) {
        return Result.success(financeBillService.page(query));
    }

    @Operation(summary = "资金单详情")
    @GetMapping("/{id}")
    public Result<FinanceBillDetailVO> detail(@PathVariable Long id) {
        return Result.success(financeBillService.detail(id));
    }

    @Operation(summary = "新增资金单草稿")
    @PostMapping
    public Result<Long> create(@RequestBody @Valid FinanceBillSaveDTO dto) {
        return Result.success(financeBillService.create(dto));
    }

    @Operation(summary = "修改草稿资金单")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid FinanceBillSaveDTO dto) {
        financeBillService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除草稿资金单")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        financeBillService.delete(id);
        return Result.success();
    }

    @Operation(summary = "审核资金单并过账")
    @PostMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id,
                              @RequestBody(required = false) @Valid FinanceBillAuditDTO dto) {
        financeBillService.audit(id, dto);
        return Result.success();
    }

    @Operation(summary = "冲销已审核资金单")
    @PostMapping("/{id}/reverse")
    public Result<Void> reverse(@PathVariable Long id) {
        financeBillService.reverse(id);
        return Result.success();
    }

    @Operation(summary = "作废草稿资金单")
    @PostMapping("/{id}/void")
    public Result<Void> voidBill(@PathVariable Long id) {
        financeBillService.voidBill(id);
        return Result.success();
    }
}
