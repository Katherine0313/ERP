package com.erp.controller;

import com.erp.common.result.Result;
import com.erp.service.WarehouseStockService;
import com.erp.vo.WarehouseInOutReportVO;
import com.erp.vo.WarehouseWarningVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/** 仓储报表与库存预警。 */
@Tag(name = "仓储管理-报表", description = "出入库汇总与库存预警")
@RequestMapping("/api/admin/warehouse/report")
@RestController
public class WarehouseReportController {

    @Resource
    private WarehouseStockService warehouseStockService;

    @Operation(summary = "出入库汇总（按仓库 / SKU / 时间段）")
    @GetMapping("/in-out")
    public Result<List<WarehouseInOutReportVO>> inOut(
            @RequestParam(required = false) Long depotId,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime start,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime end,
            @RequestParam(required = false) String keyword) {
        return Result.success(warehouseStockService.inOutReport(depotId, start, end, keyword));
    }

    @Operation(summary = "库存预警列表（低于下限或高于上限）")
    @GetMapping("/warning")
    public Result<List<WarehouseWarningVO>> warning() {
        return Result.success(warehouseStockService.warning());
    }
}
