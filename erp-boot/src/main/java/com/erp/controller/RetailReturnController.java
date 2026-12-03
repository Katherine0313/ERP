package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.RetailReturnQueryDTO;
import com.erp.dto.RetailReturnSaveDTO;
import com.erp.service.RetailReturnExportService;
import com.erp.service.RetailReturnService;
import com.erp.vo.RetailReturnAvailableItemVO;
import com.erp.vo.RetailReturnDetailVO;
import com.erp.vo.RetailReturnListVO;
import com.erp.vo.RetailReturnSourceOrderVO;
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

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/** 零售管理-零售退货接口。 */
@Tag(name = "零售管理-零售退货", description = "退货开单、审核与库存回补")
@RequestMapping("/api/admin/retail/return")
@RestController
public class RetailReturnController {

    @Resource
    private RetailReturnService retailReturnService;
    @Resource
    private RetailReturnExportService retailReturnExportService;

    @Operation(summary = "分页查询零售退货单")
    @GetMapping("/page")
    public Result<PageResult<RetailReturnListVO>> page(RetailReturnQueryDTO query) {
        return Result.success(retailReturnService.page(query));
    }

    @Operation(summary = "按小票号查原单与可退金额上限")
    @GetMapping("/source-order")
    public Result<RetailReturnSourceOrderVO> sourceOrder(@RequestParam String orderNo) {
        return Result.success(retailReturnService.getSourceOrder(orderNo));
    }

    @Operation(summary = "退货模块配置（无原单退货开关）")
    @GetMapping("/config")
    public Result<Map<String, Object>> config() {
        return Result.success(Map.of("allowNoSource", retailReturnService.isAllowNoSource()));
    }

    @Operation(summary = "查原单可退明细")
    @GetMapping("/available-items")
    public Result<List<RetailReturnAvailableItemVO>> availableItems(
            @RequestParam Long orderId,
            @RequestParam(required = false) Long excludeReturnId) {
        return Result.success(retailReturnService.getAvailableItems(orderId, excludeReturnId));
    }

    @Operation(summary = "退货单详情")
    @GetMapping("/{id}")
    public Result<RetailReturnDetailVO> detail(@PathVariable Long id) {
        return Result.success(retailReturnService.detail(id));
    }

    @Operation(summary = "新增退货单")
    @PostMapping
    public Result<Long> create(@RequestBody @Valid RetailReturnSaveDTO dto) {
        Long id = retailReturnService.create(dto);
        if (Boolean.TRUE.equals(dto.getAuditImmediately())) {
            retailReturnService.audit(id);
        }
        return Result.success(id);
    }

    @Operation(summary = "修改草稿退货单")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid RetailReturnSaveDTO dto) {
        retailReturnService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除草稿退货单（软删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        retailReturnService.delete(id);
        return Result.success();
    }

    @Operation(summary = "审核退货单")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id) {
        retailReturnService.audit(id);
        return Result.success();
    }

    @Operation(summary = "反审核退货单")
    @PutMapping("/{id}/unaudit")
    public Result<Void> unaudit(@PathVariable Long id) {
        retailReturnService.unaudit(id);
        return Result.success();
    }

    @Operation(summary = "作废退货单")
    @PutMapping("/{id}/void")
    public Result<Void> voidBill(@PathVariable Long id) {
        retailReturnService.voidBill(id);
        return Result.success();
    }

    @Operation(summary = "导出退货单")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(RetailReturnQueryDTO query) {
        byte[] data = retailReturnExportService.export(query);
        String name = "零售退货_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=" + name + ".xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(data);
    }
}
