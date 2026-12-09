package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.FinanceInoutItemQueryDTO;
import com.erp.dto.FinanceInoutItemSaveDTO;
import com.erp.service.FinanceInoutItemService;
import com.erp.vo.FinanceInoutItemListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "财务收支类别管理")
@RestController
@RequestMapping("/api/admin/finance/inout-items")
public class FinanceInoutItemController {

    @Resource
    private FinanceInoutItemService financeInoutItemService;

    @GetMapping("/page")
    @Operation(summary = "分页查询收支类别")
    public Result<PageResult<FinanceInoutItemListVO>> page(FinanceInoutItemQueryDTO query) {
        return Result.success(financeInoutItemService.page(query));
    }

    @GetMapping("/list")
    @Operation(summary = "查询收支类别下拉列表")
    public Result<List<FinanceInoutItemListVO>> list(@RequestParam(required = false) String direction,
                                                     @RequestParam(required = false) String status) {
        return Result.success(financeInoutItemService.list(direction, status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询收支类别详情")
    public Result<FinanceInoutItemListVO> detail(@PathVariable Long id) {
        return Result.success(financeInoutItemService.detail(id));
    }

    @PostMapping
    @Operation(summary = "新增收支类别")
    public Result<Long> create(@Valid @RequestBody FinanceInoutItemSaveDTO dto) {
        return Result.success(financeInoutItemService.create(dto));
    }

    @PutMapping("/{id}")
    @Operation(summary = "修改收支类别")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody FinanceInoutItemSaveDTO dto) {
        financeInoutItemService.update(id, dto);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "启用或停用收支类别")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam String status) {
        financeInoutItemService.updateStatus(id, status);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除收支类别")
    public Result<Void> delete(@PathVariable Long id) {
        financeInoutItemService.delete(id);
        return Result.success();
    }
}
