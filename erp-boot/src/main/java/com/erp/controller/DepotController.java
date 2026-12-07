package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.DepotQueryDTO;
import com.erp.dto.DepotSaveDTO;
import com.erp.service.DepotService;
import com.erp.vo.DepotVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 仓储管理-仓库档案接口。 */
@Tag(name = "仓储管理-仓库档案", description = "仓库/门店档案维护与默认仓管理")
@RequestMapping("/api/admin/warehouse/depot")
@RestController
public class DepotController {

    @Resource
    private DepotService depotService;

    @Operation(summary = "分页查询仓库")
    @GetMapping("/page")
    public Result<PageResult<DepotVO>> page(DepotQueryDTO query) {
        return Result.success(depotService.page(query));
    }

    @Operation(summary = "仓库下拉（可按类型与启用状态过滤）")
    @GetMapping("/list")
    public Result<List<DepotVO>> listOptions(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Boolean enabled) {
        return Result.success(depotService.listOptions(type, enabled));
    }

    @Operation(summary = "仓库详情")
    @GetMapping("/{id}")
    public Result<DepotVO> detail(@PathVariable Long id) {
        return Result.success(depotService.detail(id));
    }

    @Operation(summary = "新增仓库")
    @PostMapping
    public Result<Long> create(@RequestBody @Valid DepotSaveDTO dto) {
        return Result.success(depotService.create(dto));
    }

    @Operation(summary = "修改仓库")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid DepotSaveDTO dto) {
        depotService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "启用/停用仓库")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Boolean enabled) {
        depotService.updateStatus(id, enabled);
        return Result.success();
    }

    @Operation(summary = "删除仓库（软删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        depotService.delete(id);
        return Result.success();
    }
}
