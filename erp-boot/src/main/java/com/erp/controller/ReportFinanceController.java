package com.erp.controller;

import com.erp.common.result.Result;
import com.erp.dto.ReportQueryDTO;
import com.erp.service.ReportFinanceService;
import com.erp.vo.AccountStatVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 报表查询-资金类。 */
@Tag(name = "报表查询-资金", description = "账户统计")
@RequestMapping("/api/admin/report/finance")
@RestController
public class ReportFinanceController {

    @Resource
    private ReportFinanceService reportFinanceService;

    @Operation(summary = "账户统计（期初 + 本期收支 = 期末，附账面差异）")
    @GetMapping("/account/stat")
    public Result<List<AccountStatVO>> accountStat(ReportQueryDTO query) {
        return Result.success(reportFinanceService.accountStat(query));
    }
}
