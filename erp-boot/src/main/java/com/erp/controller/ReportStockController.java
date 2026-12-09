package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.ReportFlowQueryDTO;
import com.erp.dto.ReportQueryDTO;
import com.erp.service.ReportStockService;
import com.erp.vo.InOutStatVO;
import com.erp.vo.StockFlowDetailVO;
import com.erp.vo.StockFlowSummaryVO;
import com.erp.vo.TransferDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 报表查询-库存类。 */
@Tag(name = "报表查询-库存", description = "进销存统计、出入库明细与汇总、调拨明细")
@RequestMapping("/api/admin/report/stock")
@RestController
public class ReportStockController {

    @Resource
    private ReportStockService reportStockService;

    @Operation(summary = "进销存统计（按仓库/商品/类目/仓库维度）")
    @GetMapping("/in-out")
    public Result<List<InOutStatVO>> inOut(ReportQueryDTO query) {
        return Result.success(reportStockService.inOutStat(query));
    }

    @Operation(summary = "入库/出库明细（direction=IN/OUT）")
    @GetMapping("/flow/detail")
    public Result<PageResult<StockFlowDetailVO>> flowDetail(ReportFlowQueryDTO query) {
        return Result.success(reportStockService.flowDetail(query));
    }

    @Operation(summary = "入库/出库汇总（direction=IN/OUT）")
    @GetMapping("/flow/summary")
    public Result<List<StockFlowSummaryVO>> flowSummary(ReportFlowQueryDTO query) {
        return Result.success(reportStockService.flowSummary(query));
    }

    @Operation(summary = "调拨明细")
    @GetMapping("/transfer/detail")
    public Result<PageResult<TransferDetailVO>> transferDetail(ReportQueryDTO query) {
        return Result.success(reportStockService.transferDetail(query));
    }
}
