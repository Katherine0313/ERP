package com.erp.controller;

import com.erp.annotation.Log;
import com.erp.annotation.RequiresPermission;
import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.SysTenantQueryDTO;
import com.erp.dto.SysTenantSaveDTO;
import com.erp.service.SysTenantService;
import com.erp.vo.SysTenantVO;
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
import org.springframework.web.bind.annotation.RestController;

/** 系统管理-租户管理接口。 */
@Tag(name = "系统管理-租户", description = "租户档案与状态")
@RequestMapping("/api/admin/system/tenant")
@RestController
public class SysTenantController {

    @Resource
    private SysTenantService sysTenantService;

    @Operation(summary = "租户分页")
    @RequiresPermission("system:tenant:list")
    @GetMapping("/page")
    public Result<PageResult<SysTenantVO>> page(SysTenantQueryDTO query) {
        return Result.success(sysTenantService.page(query));
    }

    @Operation(summary = "新增租户")
    @RequiresPermission("system:tenant:add")
    @Log(module = "租户管理", action = "新增租户", bizType = "sys_tenant")
    @PostMapping
    public Result<Void> create(@RequestBody @Valid SysTenantSaveDTO dto) {
        sysTenantService.create(dto);
        return Result.success();
    }

    @Operation(summary = "修改租户")
    @RequiresPermission("system:tenant:edit")
    @Log(module = "租户管理", action = "修改租户", bizType = "sys_tenant")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid SysTenantSaveDTO dto) {
        sysTenantService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除租户（软删除）")
    @RequiresPermission("system:tenant:del")
    @Log(module = "租户管理", action = "删除租户", bizType = "sys_tenant")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sysTenantService.delete(id);
        return Result.success();
    }
}
