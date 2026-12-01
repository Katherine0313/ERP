package com.erp.integration.ecommerce.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.integration.ecommerce.dto.EcommerceEventVO;
import com.erp.integration.ecommerce.dto.EcommerceSyncResult;
import com.erp.integration.ecommerce.entity.SalesExternalEvent;
import com.erp.integration.ecommerce.service.EcommerceEventService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 电商 MQ 事件记录查询与人工重试。 */
@RestController
@RequestMapping("/api/admin/sale/integration/ecommerce/events")
public class EcommerceEventController {

    private final EcommerceEventService eventService;

    public EcommerceEventController(EcommerceEventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public Result<PageResult<EcommerceEventVO>> page(
            @RequestParam(required = false) String processStatus,
            @RequestParam(required = false) String sourceOrderNo,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(eventService.page(processStatus, sourceOrderNo, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public Result<SalesExternalEvent> detail(@PathVariable Long id) {
        return Result.success(eventService.detail(id));
    }

    @PostMapping("/{id}/retry")
    public Result<EcommerceSyncResult> retry(@PathVariable Long id) {
        return Result.success(eventService.retry(id));
    }
}
