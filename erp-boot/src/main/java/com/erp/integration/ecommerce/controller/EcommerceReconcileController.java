package com.erp.integration.ecommerce.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.integration.ecommerce.config.EcommerceIntegrationProperties;
import com.erp.integration.ecommerce.entity.SalesSyncReconcile;
import com.erp.integration.ecommerce.mapper.SalesSyncReconcileMapper;
import com.erp.integration.ecommerce.service.EcommerceReconcileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "销售管理-电商集成-对账", description = "电商订单对账与对账记录查询")
@RestController
@RequestMapping("/api/admin/sale/integration/ecommerce/reconcile")
public class EcommerceReconcileController {

    private final EcommerceIntegrationProperties properties;
    private final EcommerceReconcileService reconcileService;
    private final SalesSyncReconcileMapper reconcileMapper;

    public EcommerceReconcileController(EcommerceIntegrationProperties properties,
                                        EcommerceReconcileService reconcileService,
                                        SalesSyncReconcileMapper reconcileMapper) {
        this.properties = properties;
        this.reconcileService = reconcileService;
        this.reconcileMapper = reconcileMapper;
    }

    @Operation(summary = "执行指定日期对账（默认昨天）")
    @PostMapping
    public Result<SalesSyncReconcile> reconcile(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate target = date == null ? LocalDate.now().minusDays(1) : date;
        return Result.success(reconcileService.reconcile(target));
    }

    @Operation(summary = "对账记录分页")
    @GetMapping("/runs")
    public Result<PageResult<SalesSyncReconcile>> runs(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        int page = Math.max(1, pageNum);
        int size = Math.max(1, Math.min(pageSize, 100));
        long total = reconcileMapper.countPage(properties.getSourceSystem());
        List<SalesSyncReconcile> records = total == 0
                ? List.of()
                : reconcileMapper.selectPage(properties.getSourceSystem(), (page - 1) * size, size);
        return Result.success(PageResult.of(total, records));
    }

    @Operation(summary = "对账记录详情")
    @GetMapping("/runs/{id}")
    public Result<SalesSyncReconcile> run(@PathVariable Long id) {
        SalesSyncReconcile record = reconcileMapper.selectById(id);
        if (record == null) {
            return Result.error(404, "对账记录不存在");
        }
        return Result.success(record);
    }
}
