package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.dto.PurchaseRequisitionSaveDTO;
import com.erp.dto.RequisitionToOrderDTO;
import com.erp.entity.PurchaseRequisition;
import com.erp.service.PurchaseRequisitionService;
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

/** 采购管理-请购单接口。 */
@Tag(name = "采购管理-请购单", description = "请购单维护与转采购订单")
@RequestMapping("/api/admin/purchase/requisition")
@RestController
public class PurchaseRequisitionController {

    @Resource
    private PurchaseRequisitionService requisitionService;

    @Operation(summary = "分页查询请购单")
    @GetMapping("/page")
    public Result<PageResult<PurchaseRequisition>> page(PurchaseBillQueryDTO query) {
        return Result.success(requisitionService.page(query));
    }

    @Operation(summary = "请购单详情")
    @GetMapping("/{id}")
    public Result<PurchaseRequisition> detail(@PathVariable Long id) {
        return Result.success(requisitionService.detail(id));
    }

    @Operation(summary = "新增请购单")
    @PostMapping
    public Result<Long> create(@RequestBody @Valid PurchaseRequisitionSaveDTO dto) {
        return Result.success(requisitionService.create(dto));
    }

    @Operation(summary = "修改请购单")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id,
                               @RequestBody @Valid PurchaseRequisitionSaveDTO dto) {
        requisitionService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除请购单（软删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        requisitionService.delete(id);
        return Result.success();
    }

    @Operation(summary = "审核请购单")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id) {
        requisitionService.audit(id);
        return Result.success();
    }

    @Operation(summary = "反审核请购单")
    @PutMapping("/{id}/unaudit")
    public Result<Void> unaudit(@PathVariable Long id) {
        requisitionService.unaudit(id);
        return Result.success();
    }

    @Operation(summary = "作废请购单")
    @PutMapping("/{id}/void")
    public Result<Void> voidBill(@PathVariable Long id) {
        requisitionService.voidBill(id);
        return Result.success();
    }

    @Operation(summary = "请购单转采购订单，返回采购订单 id")
    @PostMapping("/{id}/to-order")
    public Result<Long> toOrder(@PathVariable Long id,
                                @RequestBody @Valid RequisitionToOrderDTO dto) {
        return Result.success(requisitionService.toOrder(id, dto));
    }
}
