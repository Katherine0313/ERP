package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.SaleOrderQueryDTO;
import com.erp.dto.SaleOrderSaveDTO;
import com.erp.service.SaleOrderService;
import com.erp.vo.SaleOrderDetailVO;
import com.erp.vo.SaleOrderListVO;
import com.erp.vo.SalePriceVO;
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

/** 销售订单管理接口。 */
@Tag(name = "销售管理-销售订单", description = "销售订单维护")
@RequestMapping("/api/admin/sale/order")
@RestController
public class SaleOrderController {

    @Resource
    private SaleOrderService saleOrderService;

    @Operation(summary = "分页查询销售订单")
    @GetMapping("/page")
    public Result<PageResult<SaleOrderListVO>> page(SaleOrderQueryDTO query) {
        return Result.success(saleOrderService.page(query));
    }

    @Operation(summary = "销售订单详情")
    @GetMapping("/{id}")
    public Result<SaleOrderDetailVO> detail(@PathVariable Long id) {
        return Result.success(saleOrderService.detail(id));
    }

    @Operation(summary = "销售取价")
    @GetMapping("/price")
    public Result<SalePriceVO> price(@RequestParam Long customerId,
                                     @RequestParam Long skuId,
                                     @RequestParam(required = false) Long unitId) {
        return Result.success(saleOrderService.price(customerId, skuId, unitId));
    }

    @Operation(summary = "新增销售订单")
    @PostMapping
    public Result<Void> create(@RequestBody @Valid SaleOrderSaveDTO dto) {
        saleOrderService.create(dto);
        return Result.success();
    }

    @Operation(summary = "修改销售订单")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid SaleOrderSaveDTO dto) {
        saleOrderService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除销售订单（软删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        saleOrderService.delete(id);
        return Result.success();
    }

    @Operation(summary = "审核销售订单")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id) {
        saleOrderService.audit(id);
        return Result.success();
    }

    @Operation(summary = "反审核销售订单")
    @PutMapping("/{id}/unaudit")
    public Result<Void> unaudit(@PathVariable Long id) {
        saleOrderService.unaudit(id);
        return Result.success();
    }

    @Operation(summary = "作废销售订单")
    @PutMapping("/{id}/void")
    public Result<Void> voidBill(@PathVariable Long id) {
        saleOrderService.voidBill(id);
        return Result.success();
    }
}
