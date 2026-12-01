package com.erp.integration.ecommerce.controller;

import com.erp.common.result.Result;
import com.erp.integration.ecommerce.dto.EcommercePullResult;
import com.erp.integration.ecommerce.dto.EcommerceSyncResult;
import com.erp.integration.ecommerce.service.EcommerceIntegrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "销售管理-电商订单集成")
@RestController
@RequestMapping("/api/admin/sale/integration/ecommerce")
public class EcommerceIntegrationController {

    private final EcommerceIntegrationService integrationService;

    public EcommerceIntegrationController(EcommerceIntegrationService integrationService) {
        this.integrationService = integrationService;
    }

    @Operation(summary = "手动增量拉取电商订单")
    @PostMapping("/pull")
    public Result<EcommercePullResult> pull() {
        return Result.success(integrationService.pull());
    }

    @Operation(summary = "按外部单号手动补单")
    @PostMapping("/sync/{orderNo}")
    public Result<EcommerceSyncResult> sync(@PathVariable String orderNo) {
        return Result.success(integrationService.syncByOrderNo(orderNo));
    }
}
