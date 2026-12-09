package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.SupplierQueryDTO;
import com.erp.dto.SupplierSaveDTO;
import com.erp.entity.Supplier;
import com.erp.service.SupplierService;
import com.erp.vo.SupplierVO;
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

/** 供应商档案管理接口。 */
@Tag(name = "基础资料-供应商", description = "供应商档案维护")
@RequestMapping("/api/admin/supplier")
@RestController
public class SupplierController {

    @Resource
    private SupplierService supplierService;

    @Operation(summary = "分页查询供应商")
    @GetMapping("/page")
    public Result<PageResult<SupplierVO>> page(SupplierQueryDTO query) {
        return Result.success(supplierService.page(query));
    }

    @Operation(summary = "启用供应商下拉")
    @GetMapping("/list")
    public Result<List<SupplierVO>> listOptions(@RequestParam(required = false) String keyword) {
        return Result.success(supplierService.listOptions(keyword));
    }

    @Operation(summary = "供应商详情")
    @GetMapping("/{id}")
    public Result<Supplier> detail(@PathVariable Long id) {
        return Result.success(supplierService.detail(id));
    }

    @Operation(summary = "新增供应商")
    @PostMapping
    public Result<Long> create(@RequestBody @Valid SupplierSaveDTO dto) {
        return Result.success(supplierService.create(dto));
    }

    @Operation(summary = "修改供应商")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid SupplierSaveDTO dto) {
        supplierService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "启用/停用供应商")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Boolean enabled) {
        supplierService.updateStatus(id, enabled);
        return Result.success();
    }

    @Operation(summary = "删除供应商（软删除，已被单据引用时拒绝）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        supplierService.delete(id);
        return Result.success();
    }
}
