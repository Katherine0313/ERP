package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.SaleReturnQueryDTO;
import com.erp.dto.SaleReturnSaveDTO;
import com.erp.integration.ecommerce.service.SaleReturnIntegrationService;
import com.erp.service.SaleReturnExportService;
import com.erp.service.SaleReturnService;
import com.erp.vo.SaleReturnAvailableItemVO;
import com.erp.vo.SaleReturnDetailVO;
import com.erp.vo.SaleReturnListVO;
import com.erp.vo.SaleReturnPullResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** 销售退货管理接口。 */
@Tag(name = "销售管理-销售退货", description = "销售退货维护")
@RequestMapping("/api/admin/sale/return")
@RestController
public class SaleReturnController {

    private static final String XLSX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final DateTimeFormatter FILE_TIME =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Resource
    private SaleReturnService saleReturnService;
    @Resource
    private SaleReturnExportService saleReturnExportService;
    @Resource
    private SaleReturnIntegrationService saleReturnIntegrationService;

    @Operation(summary = "分页查询销售退货单")
    @GetMapping("/page")
    public Result<PageResult<SaleReturnListVO>> page(SaleReturnQueryDTO query) {
        return Result.success(saleReturnService.page(query));
    }

    @Operation(summary = "销售退货单详情")
    @GetMapping("/{id}")
    public Result<SaleReturnDetailVO> detail(@PathVariable Long id) {
        return Result.success(saleReturnService.detail(id));
    }

    @Operation(summary = "源订单可退明细")
    @GetMapping("/available-items")
    public Result<List<SaleReturnAvailableItemVO>> availableItems(@RequestParam Long orderId) {
        return Result.success(saleReturnService.availableItems(orderId));
    }

    @Operation(summary = "新增销售退货单（草稿）")
    @PostMapping
    public Result<Long> create(@RequestBody @Valid SaleReturnSaveDTO dto) {
        return Result.success(saleReturnService.create(dto));
    }

    @Operation(summary = "修改销售退货单（仅草稿）")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid SaleReturnSaveDTO dto) {
        saleReturnService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除销售退货单（软删除，仅草稿）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        saleReturnService.delete(id);
        return Result.success();
    }

    @Operation(summary = "审核销售退货单")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id) {
        saleReturnService.audit(id);
        return Result.success();
    }

    @Operation(summary = "作废销售退货单")
    @PutMapping("/{id}/void")
    public Result<Void> voidBill(@PathVariable Long id) {
        saleReturnService.voidBill(id);
        return Result.success();
    }

    @Operation(summary = "按电商订单拉取售后单并生成退货草稿")
    @PostMapping("/pull-ecommerce")
    public Result<SaleReturnPullResultVO> pullEcommerce(@RequestParam String orderNo) {
        return Result.success(saleReturnIntegrationService.pull(orderNo));
    }

    @Operation(summary = "导出销售退货单")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(SaleReturnQueryDTO query) {
        byte[] data = saleReturnExportService.export(query);
        String fileName = "销售退货_" + FILE_TIME.format(LocalDateTime.now()) + ".xlsx";
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                .contentType(MediaType.parseMediaType(XLSX_CONTENT_TYPE))
                .body(data);
    }
}
