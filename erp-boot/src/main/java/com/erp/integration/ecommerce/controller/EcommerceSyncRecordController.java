package com.erp.integration.ecommerce.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.integration.ecommerce.dto.EcommerceSyncOverviewVO;
import com.erp.integration.ecommerce.dto.EcommerceSyncRecordVO;
import com.erp.integration.ecommerce.dto.EcommerceSyncResult;
import com.erp.integration.ecommerce.service.EcommerceIntegrationService;
import com.erp.integration.ecommerce.service.EcommerceSyncRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@Tag(name = "销售管理-电商集成-同步记录", description = "电商订单同步记录、重试、忽略与同步概览")
@RestController
@RequestMapping("/api/admin/sale/integration/ecommerce")
public class EcommerceSyncRecordController {

    private final EcommerceSyncRecordService recordService;
    private final EcommerceIntegrationService integrationService;

    public EcommerceSyncRecordController(EcommerceSyncRecordService recordService,
                                         EcommerceIntegrationService integrationService) {
        this.recordService = recordService;
        this.integrationService = integrationService;
    }

    @Operation(summary = "同步记录分页")
    @GetMapping("/orders")
    public Result<PageResult<EcommerceSyncRecordVO>> page(
            @RequestParam(required = false) String syncStatus,
            @RequestParam(required = false) String sourceOrderNo,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(recordService.page(syncStatus, sourceOrderNo,
                startTime, endTime, pageNum, pageSize));
    }

    @Operation(summary = "同步记录详情（含原始报文）")
    @GetMapping("/orders/{id}")
    public Result<EcommerceSyncRecordVO> detail(@PathVariable Long id) {
        return Result.success(recordService.detail(id));
    }

    @Operation(summary = "重试失败同步记录")
    @PostMapping("/orders/{id}/retry")
    public Result<EcommerceSyncResult> retry(@PathVariable Long id) {
        return Result.success(integrationService.retry(id));
    }

    @Operation(summary = "忽略失败同步记录")
    @PostMapping("/orders/{id}/ignore")
    public Result<Void> ignore(@PathVariable Long id) {
        integrationService.ignore(id);
        return Result.success();
    }

    @Operation(summary = "同步概览（总数/状态分布/游标/最近对账）")
    @GetMapping("/overview")
    public Result<EcommerceSyncOverviewVO> overview() {
        return Result.success(recordService.overview());
    }
}
