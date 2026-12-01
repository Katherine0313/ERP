package com.erp.integration.ecommerce.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.integration.ecommerce.dto.EcommerceSyncOverviewVO;
import com.erp.integration.ecommerce.dto.EcommerceSyncRecordVO;
import com.erp.integration.ecommerce.dto.EcommerceSyncResult;
import com.erp.integration.ecommerce.service.EcommerceIntegrationService;
import com.erp.integration.ecommerce.service.EcommerceSyncRecordService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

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

    @GetMapping("/orders/{id}")
    public Result<EcommerceSyncRecordVO> detail(@PathVariable Long id) {
        return Result.success(recordService.detail(id));
    }

    @PostMapping("/orders/{id}/retry")
    public Result<EcommerceSyncResult> retry(@PathVariable Long id) {
        return Result.success(integrationService.retry(id));
    }

    @PostMapping("/orders/{id}/ignore")
    public Result<Void> ignore(@PathVariable Long id) {
        integrationService.ignore(id);
        return Result.success();
    }

    @GetMapping("/overview")
    public Result<EcommerceSyncOverviewVO> overview() {
        return Result.success(recordService.overview());
    }
}
