package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.RetailOrderQueryDTO;
import com.erp.dto.RetailOrderSaveDTO;
import com.erp.service.RetailOrderExportService;
import com.erp.service.RetailOrderService;
import com.erp.vo.RetailOrderDetailVO;
import com.erp.vo.RetailOrderListVO;
import com.erp.vo.RetailSkuOptionVO;
import com.erp.vo.RetailStockVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** 零售管理-零售开单接口。 */
@Tag(name = "零售管理-零售开单", description = "零售单维护、审核与库存查询")
@RequestMapping("/api/admin/retail/order")
@RestController
public class RetailOrderController {

    @Resource
    private RetailOrderService retailOrderService;
    @Resource
    private RetailOrderExportService retailOrderExportService;

    @Operation(summary = "分页查询零售单")
    @GetMapping("/page")
    public Result<PageResult<RetailOrderListVO>> page(RetailOrderQueryDTO query) {
        return Result.success(retailOrderService.page(query));
    }

    @Operation(summary = "开单 SKU 搜索")
    @GetMapping("/sku-options")
    public Result<List<RetailSkuOptionVO>> skuOptions(@RequestParam(required = false) String keyword) {
        return Result.success(retailOrderService.searchSkuOptions(keyword));
    }

    @Operation(summary = "查询 SKU 可用库存")
    @GetMapping("/stock")
    public Result<RetailStockVO> stock(@RequestParam Long skuId,
                                       @RequestParam(required = false) Long depotId) {
        return Result.success(retailOrderService.getStock(skuId, depotId));
    }

    @Operation(summary = "零售单详情")
    @GetMapping("/{id}")
    public Result<RetailOrderDetailVO> detail(@PathVariable Long id) {
        return Result.success(retailOrderService.detail(id));
    }

    @Operation(summary = "新增零售单")
    @PostMapping
    public Result<Long> create(@RequestBody @Valid RetailOrderSaveDTO dto) {
        Long id = retailOrderService.create(dto);
        if (Boolean.TRUE.equals(dto.getAuditImmediately())) {
            retailOrderService.audit(id);
        }
        return Result.success(id);
    }

    @Operation(summary = "修改草稿零售单")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid RetailOrderSaveDTO dto) {
        retailOrderService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除草稿零售单（软删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        retailOrderService.delete(id);
        return Result.success();
    }

    @Operation(summary = "审核零售单")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id) {
        retailOrderService.audit(id);
        return Result.success();
    }

    @Operation(summary = "反审核零售单")
    @PutMapping("/{id}/unaudit")
    public Result<Void> unaudit(@PathVariable Long id) {
        retailOrderService.unaudit(id);
        return Result.success();
    }

    @Operation(summary = "作废零售单")
    @PutMapping("/{id}/void")
    public Result<Void> voidBill(@PathVariable Long id) {
        retailOrderService.voidBill(id);
        return Result.success();
    }

    @Operation(summary = "导出零售单")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(RetailOrderQueryDTO query) {
        byte[] data = retailOrderExportService.export(query);
        String name = "零售单_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=" + name + ".xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(data);
    }
}
