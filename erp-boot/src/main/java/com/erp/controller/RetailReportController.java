package com.erp.controller;

import com.erp.common.result.Result;
import com.erp.dto.RetailReportQueryDTO;
import com.erp.service.RetailReportService;
import com.erp.vo.RetailReportByPayVO;
import com.erp.vo.RetailReportBySalerVO;
import com.erp.vo.RetailReportSummaryVO;
import com.erp.vo.RetailReportTrendVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 零售统计。 */
@Tag(name = "零售管理-统计", description = "零售额/退货额/净额汇总与趋势")
@RequestMapping("/api/admin/retail/report")
@RestController
public class RetailReportController {

    @Resource
    private RetailReportService retailReportService;

    @Operation(summary = "汇总：零售额/退货额/净额")
    @GetMapping("/summary")
    public Result<RetailReportSummaryVO> summary(RetailReportQueryDTO query) {
        return Result.success(retailReportService.summary(query));
    }

    @Operation(summary = "按日趋势")
    @GetMapping("/trend")
    public Result<List<RetailReportTrendVO>> trend(RetailReportQueryDTO query) {
        return Result.success(retailReportService.trend(query));
    }

    @Operation(summary = "按收银员")
    @GetMapping("/by-saler")
    public Result<List<RetailReportBySalerVO>> bySaler(RetailReportQueryDTO query) {
        return Result.success(retailReportService.bySaler(query));
    }

    @Operation(summary = "按收款方式 / 退款方式")
    @GetMapping("/by-pay")
    public Result<Map<String, List<RetailReportByPayVO>>> byPay(RetailReportQueryDTO query) {
        return Result.success(retailReportService.byPay(query));
    }
}
