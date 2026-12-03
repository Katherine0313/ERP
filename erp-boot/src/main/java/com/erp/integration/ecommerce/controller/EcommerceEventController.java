package com.erp.integration.ecommerce.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.integration.ecommerce.dto.EcommerceEventVO;
import com.erp.integration.ecommerce.dto.EcommerceSyncResult;
import com.erp.integration.ecommerce.entity.SalesExternalEvent;
import com.erp.integration.ecommerce.service.EcommerceEventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 电商 MQ 事件记录查询与人工重试。 */
@Tag(name = "销售管理-电商集成-事件", description = "电商 MQ 事件记录查询与人工重试")
@RestController
@RequestMapping("/api/admin/sale/integration/ecommerce/events")
public class EcommerceEventController {

    private final EcommerceEventService eventService;

    public EcommerceEventController(EcommerceEventService eventService) {
        this.eventService = eventService;
    }

    @Operation(summary = "事件记录分页")
    @GetMapping
    public Result<PageResult<EcommerceEventVO>> page(
            @RequestParam(required = false) String processStatus,
            @RequestParam(required = false) String sourceOrderNo,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(eventService.page(processStatus, sourceOrderNo, pageNum, pageSize));
    }

    @Operation(summary = "事件详情（含原始报文）")
    @GetMapping("/{id}")
    public Result<SalesExternalEvent> detail(@PathVariable Long id) {
        return Result.success(eventService.detail(id));
    }

    @Operation(summary = "人工重试失败事件")
    @PostMapping("/{id}/retry")
    public Result<EcommerceSyncResult> retry(@PathVariable Long id) {
        return Result.success(eventService.retry(id));
    }
}
