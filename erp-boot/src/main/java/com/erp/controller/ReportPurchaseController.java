package com.erp.controller;

import com.erp.common.result.Result;
import com.erp.dto.ReportQueryDTO;
import com.erp.service.ReportPurchaseService;
import com.erp.vo.PurchaseStatVO;
import com.erp.vo.SupplierStatementVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** 报表查询-采购类。 */
@Tag(name = "报表查询-采购", description = "采购统计、供应商对账")
@RequestMapping("/api/admin/report/purchase")
@RestController
public class ReportPurchaseController {

    @Resource
    private ReportPurchaseService reportPurchaseService;

    @Operation(summary = "采购统计（供应商 × SKU，退货冲减）")
    @GetMapping("/stat")
    public Result<List<PurchaseStatVO>> stat(ReportQueryDTO query) {
        return Result.success(reportPurchaseService.purchaseStat(query));
    }

    @Operation(summary = "供应商对账（一期为采购往来，不含付款）")
    @GetMapping("/supplier/statement")
    public Result<SupplierStatementVO> supplierStatement(
            @RequestParam Long supplierId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return Result.success(reportPurchaseService.supplierStatement(supplierId, startDate, endDate));
    }
}
