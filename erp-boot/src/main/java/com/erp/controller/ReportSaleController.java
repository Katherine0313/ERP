package com.erp.controller;

import com.erp.common.result.Result;
import com.erp.dto.ReportQueryDTO;
import com.erp.service.ReportSaleService;
import com.erp.vo.SaleStatVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 报表查询-销售类。 */
@Tag(name = "报表查询-销售", description = "销售统计")
@RequestMapping("/api/admin/report/sale")
@RestController
public class ReportSaleController {

    @Resource
    private ReportSaleService reportSaleService;

    @Operation(summary = "销售统计（SKU，退货冲减，不含零售）")
    @GetMapping("/stat")
    public Result<List<SaleStatVO>> stat(ReportQueryDTO query) {
        return Result.success(reportSaleService.saleStat(query));
    }
}
