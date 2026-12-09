package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.dto.PurchaseReturnSaveDTO;
import com.erp.entity.PurchaseReturn;
import com.erp.service.PurchaseReturnService;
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

/** 采购管理-采购退货接口。 */
@Tag(name = "采购管理-采购退货", description = "采购退货维护与审核")
@RequestMapping("/api/admin/purchase/return")
@RestController
public class PurchaseReturnController {

    @Resource
    private PurchaseReturnService returnService;

    @Operation(summary = "分页查询采购退货单")
    @GetMapping("/page")
    public Result<PageResult<PurchaseReturn>> page(PurchaseBillQueryDTO query) {
        return Result.success(returnService.page(query));
    }

    @Operation(summary = "采购退货单详情")
    @GetMapping("/{id}")
    public Result<PurchaseReturn> detail(@PathVariable Long id) {
        return Result.success(returnService.detail(id));
    }

    @Operation(summary = "新增采购退货单")
    @PostMapping
    public Result<Long> create(@RequestBody @Valid PurchaseReturnSaveDTO dto) {
        return Result.success(returnService.create(dto));
    }

    @Operation(summary = "修改采购退货单")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id,
                               @RequestBody @Valid PurchaseReturnSaveDTO dto) {
        returnService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除采购退货单（软删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        returnService.delete(id);
        return Result.success();
    }

    @Operation(summary = "审核采购退货单（冲减库存）")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id) {
        returnService.audit(id);
        return Result.success();
    }

    @Operation(summary = "反审核采购退货单（回补库存）")
    @PutMapping("/{id}/unaudit")
    public Result<Void> unaudit(@PathVariable Long id) {
        returnService.unaudit(id);
        return Result.success();
    }

    @Operation(summary = "作废采购退货单")
    @PutMapping("/{id}/void")
    public Result<Void> voidBill(@PathVariable Long id) {
        returnService.voidBill(id);
        return Result.success();
    }
}
