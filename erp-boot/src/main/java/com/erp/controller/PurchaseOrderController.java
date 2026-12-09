package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.dto.PurchaseOrderSaveDTO;
import com.erp.entity.PurchaseOrder;
import com.erp.entity.PurchaseOrderItem;
import com.erp.service.PurchaseOrderService;
import com.erp.vo.PurchasePriceVO;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 采购管理-采购订单接口。 */
@Tag(name = "采购管理-采购订单", description = "采购订单维护")
@RequestMapping("/api/admin/purchase/order")
@RestController
public class PurchaseOrderController {

    @Resource
    private PurchaseOrderService orderService;

    @Operation(summary = "分页查询采购订单")
    @GetMapping("/page")
    public Result<PageResult<PurchaseOrder>> page(PurchaseBillQueryDTO query) {
        return Result.success(orderService.page(query));
    }

    @Operation(summary = "采购订单详情")
    @GetMapping("/{id}")
    public Result<PurchaseOrder> detail(@PathVariable Long id) {
        return Result.success(orderService.detail(id));
    }

    @Operation(summary = "可入库订单下拉")
    @GetMapping("/open")
    public Result<List<PurchaseOrder>> open(@RequestParam(required = false) Long supplierId) {
        return Result.success(orderService.open(supplierId));
    }

    @Operation(summary = "订单可入库明细")
    @GetMapping("/{id}/available-items")
    public Result<List<PurchaseOrderItem>> availableItems(@PathVariable Long id) {
        return Result.success(orderService.availableItems(id));
    }

    @Operation(summary = "采购取价")
    @GetMapping("/price")
    public Result<PurchasePriceVO> price(@RequestParam(required = false) Long supplierId,
                                         @RequestParam Long skuId,
                                         @RequestParam(required = false) Long unitId) {
        return Result.success(orderService.price(supplierId, skuId, unitId));
    }

    @Operation(summary = "新增采购订单")
    @PostMapping
    public Result<Long> create(@RequestBody @Valid PurchaseOrderSaveDTO dto) {
        return Result.success(orderService.create(dto));
    }

    @Operation(summary = "修改采购订单")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id,
                               @RequestBody @Valid PurchaseOrderSaveDTO dto) {
        orderService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除采购订单（软删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        orderService.delete(id);
        return Result.success();
    }

    @Operation(summary = "审核采购订单")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id) {
        orderService.audit(id);
        return Result.success();
    }

    @Operation(summary = "反审核采购订单")
    @PutMapping("/{id}/unaudit")
    public Result<Void> unaudit(@PathVariable Long id) {
        orderService.unaudit(id);
        return Result.success();
    }

    @Operation(summary = "作废采购订单")
    @PutMapping("/{id}/void")
    public Result<Void> voidBill(@PathVariable Long id) {
        orderService.voidBill(id);
        return Result.success();
    }
}
