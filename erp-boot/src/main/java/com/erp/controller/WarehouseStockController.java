package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.WarehouseStockAdjustDTO;
import com.erp.dto.WarehouseStockFlowQueryDTO;
import com.erp.dto.WarehouseStockPolicyDTO;
import com.erp.dto.WarehouseStockQueryDTO;
import com.erp.service.WarehouseStockService;
import com.erp.vo.WarehouseStockFlowVO;
import com.erp.vo.WarehouseStockSummaryVO;
import com.erp.vo.WarehouseStockVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 仓储库存查询、上下限、调整与盘点快照。 */
@Tag(name = "仓储管理-库存", description = "库存结存、流水、上下限、调整与盘点快照")
@RequestMapping("/api/admin/warehouse")
@RestController
public class WarehouseStockController {

    @Resource
    private WarehouseStockService warehouseStockService;

    @Operation(summary = "库存结存分页（仓库、类目、关键字、仅看有库存、仅看预警）")
    @GetMapping("/stock/page")
    public Result<PageResult<WarehouseStockVO>> page(WarehouseStockQueryDTO query) {
        return Result.success(warehouseStockService.page(query));
    }

    @Operation(summary = "按商品跨仓汇总库存")
    @GetMapping("/stock/summary")
    public Result<List<WarehouseStockSummaryVO>> summary() {
        return Result.success(warehouseStockService.summary());
    }

    @Operation(summary = "库存流水分页（仓库、SKU、类型、时间范围）")
    @GetMapping("/stock/flow/page")
    public Result<PageResult<WarehouseStockFlowVO>> flowPage(WarehouseStockFlowQueryDTO query) {
        return Result.success(warehouseStockService.flowPage(query));
    }

    @Operation(summary = "设置库存上下限")
    @PutMapping("/stock/policy")
    public Result<Void> policy(@RequestBody @Valid WarehouseStockPolicyDTO dto) {
        warehouseStockService.setPolicy(dto);
        return Result.success();
    }

    @Operation(summary = "库存调整（设定目标数量）")
    @PostMapping("/stock/adjust")
    public Result<Void> adjust(@RequestBody @Valid WarehouseStockAdjustDTO dto) {
        warehouseStockService.adjust(dto);
        return Result.success();
    }

    @Operation(summary = "盘点快照：按仓库拉取当前有库存的 SKU")
    @GetMapping("/check/snapshot")
    public Result<List<WarehouseStockVO>> snapshot(
            @RequestParam(required = false) Long depotId) {
        return Result.success(warehouseStockService.snapshot(depotId));
    }
}
