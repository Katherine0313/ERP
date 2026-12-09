package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.dto.PurchaseInSaveDTO;
import com.erp.entity.PurchaseIn;
import com.erp.entity.PurchaseInItem;
import com.erp.service.PurchaseInService;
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

import java.util.List;

/** 采购管理-采购入库接口。 */
@Tag(name = "采购管理-采购入库", description = "采购入库维护与审核")
@RequestMapping("/api/admin/purchase/in")
@RestController
public class PurchaseInController {

    @Resource
    private PurchaseInService inService;

    @Operation(summary = "分页查询采购入库单")
    @GetMapping("/page")
    public Result<PageResult<PurchaseIn>> page(PurchaseBillQueryDTO query) {
        return Result.success(inService.page(query));
    }

    @Operation(summary = "采购入库单详情")
    @GetMapping("/{id}")
    public Result<PurchaseIn> detail(@PathVariable Long id) {
        return Result.success(inService.detail(id));
    }

    @Operation(summary = "原入库单可退明细")
    @GetMapping("/{id}/available-items")
    public Result<List<PurchaseInItem>> availableItems(@PathVariable Long id) {
        return Result.success(inService.availableItems(id));
    }

    @Operation(summary = "新增采购入库单")
    @PostMapping
    public Result<Long> create(@RequestBody @Valid PurchaseInSaveDTO dto) {
        return Result.success(inService.create(dto));
    }

    @Operation(summary = "修改采购入库单")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid PurchaseInSaveDTO dto) {
        inService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除采购入库单（软删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        inService.delete(id);
        return Result.success();
    }

    @Operation(summary = "审核采购入库单（写库存）")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id) {
        inService.audit(id);
        return Result.success();
    }

    @Operation(summary = "反审核采购入库单（冲销库存）")
    @PutMapping("/{id}/unaudit")
    public Result<Void> unaudit(@PathVariable Long id) {
        inService.unaudit(id);
        return Result.success();
    }

    @Operation(summary = "作废采购入库单")
    @PutMapping("/{id}/void")
    public Result<Void> voidBill(@PathVariable Long id) {
        inService.voidBill(id);
        return Result.success();
    }
}
