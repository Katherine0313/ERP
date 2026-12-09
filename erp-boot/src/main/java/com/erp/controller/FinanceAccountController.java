package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.FinanceAccountQueryDTO;
import com.erp.dto.FinanceAccountSaveDTO;
import com.erp.service.FinanceAccountService;
import com.erp.vo.FinanceAccountListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "财务账户管理")
@RestController
@RequestMapping("/api/admin/finance/accounts")
public class FinanceAccountController {

    @Resource
    private FinanceAccountService financeAccountService;

    @GetMapping("/page")
    @Operation(summary = "分页查询财务账户")
    public Result<PageResult<FinanceAccountListVO>> page(FinanceAccountQueryDTO query) {
        return Result.success(financeAccountService.page(query));
    }

    @GetMapping("/list")
    @Operation(summary = "查询账户下拉列表")
    public Result<List<FinanceAccountListVO>> list(@RequestParam(required = false) String accountType,
                                                   @RequestParam(required = false) String status) {
        return Result.success(financeAccountService.list(accountType, status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询财务账户详情")
    public Result<FinanceAccountListVO> detail(@PathVariable Long id) {
        return Result.success(financeAccountService.detail(id));
    }

    @PostMapping
    @Operation(summary = "新增财务账户")
    public Result<Long> create(@Valid @RequestBody FinanceAccountSaveDTO dto) {
        return Result.success(financeAccountService.create(dto));
    }

    @PutMapping("/{id}")
    @Operation(summary = "修改财务账户")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody FinanceAccountSaveDTO dto) {
        financeAccountService.update(id, dto);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "启用或停用财务账户")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam String status) {
        financeAccountService.updateStatus(id, status);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除财务账户")
    public Result<Void> delete(@PathVariable Long id) {
        financeAccountService.delete(id);
        return Result.success();
    }
}
