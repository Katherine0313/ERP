package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.StockBillQueryDTO;
import com.erp.dto.StockBillSaveDTO;
import com.erp.service.StockBillService;
import com.erp.vo.StockBillDetailVO;
import com.erp.vo.StockBillListVO;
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

/** 仓储管理-库存单据接口，批次③只开放入库单与出库单。 */
@Tag(name = "仓储管理-库存单据", description = "入库单与出库单维护、审核、反审核与作废")
@RequestMapping("/api/admin/warehouse/bill")
@RestController
public class StockBillController {

    @Resource
    private StockBillService stockBillService;

    @Operation(summary = "分页查询库存单据")
    @GetMapping("/page")
    public Result<PageResult<StockBillListVO>> page(StockBillQueryDTO query) {
        return Result.success(stockBillService.page(query));
    }

    @Operation(summary = "库存单据详情")
    @GetMapping("/{id}")
    public Result<StockBillDetailVO> detail(@PathVariable Long id) {
        return Result.success(stockBillService.detail(id));
    }

    @Operation(summary = "新增库存单据草稿")
    @PostMapping
    public Result<Long> create(@RequestBody @Valid StockBillSaveDTO dto) {
        Long id = stockBillService.create(dto);
        if (Boolean.TRUE.equals(dto.getAuditImmediately())) {
            stockBillService.audit(id);
        }
        return Result.success(id);
    }

    @Operation(summary = "修改草稿库存单据")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid StockBillSaveDTO dto) {
        stockBillService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除库存单据")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        stockBillService.delete(id);
        return Result.success();
    }

    @Operation(summary = "审核库存单据")
    @PostMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id) {
        stockBillService.audit(id);
        return Result.success();
    }

    @Operation(summary = "反审核库存单据")
    @PostMapping("/{id}/unaudit")
    public Result<Void> unaudit(@PathVariable Long id) {
        stockBillService.unaudit(id);
        return Result.success();
    }

    @Operation(summary = "作废库存单据")
    @PostMapping("/{id}/void")
    public Result<Void> voidBill(@PathVariable Long id) {
        stockBillService.voidBill(id);
        return Result.success();
    }
}
