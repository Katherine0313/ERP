package com.erp.controller;

import com.erp.annotation.Log;
import com.erp.annotation.RequiresPermission;
import com.erp.common.result.Result;
import com.erp.dto.SysDeptQueryDTO;
import com.erp.dto.SysDeptSaveDTO;
import com.erp.service.SysDeptService;
import com.erp.vo.SysDeptVO;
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

import java.util.List;

/** 系统管理-部门管理接口。 */
@Tag(name = "系统管理-部门", description = "组织架构维护")
@RequestMapping("/api/admin/system/dept")
@RestController
public class SysDeptController {

    @Resource
    private SysDeptService sysDeptService;

    @Operation(summary = "部门树")
    @RequiresPermission("system:dept:list")
    @GetMapping("/tree")
    public Result<List<SysDeptVO>> tree(SysDeptQueryDTO query) {
        return Result.success(sysDeptService.tree(query));
    }

    @Operation(summary = "部门详情")
    @RequiresPermission("system:dept:list")
    @GetMapping("/{id}")
    public Result<SysDeptVO> detail(@PathVariable Long id) {
        return Result.success(sysDeptService.detail(id));
    }

    @Operation(summary = "新增部门")
    @RequiresPermission("system:dept:add")
    @Log(module = "部门管理", action = "新增部门", bizType = "sys_dept")
    @PostMapping
    public Result<Void> create(@RequestBody @Valid SysDeptSaveDTO dto) {
        sysDeptService.create(dto);
        return Result.success();
    }

    @Operation(summary = "修改部门")
    @RequiresPermission("system:dept:edit")
    @Log(module = "部门管理", action = "修改部门", bizType = "sys_dept")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid SysDeptSaveDTO dto) {
        sysDeptService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除部门（软删除）")
    @RequiresPermission("system:dept:del")
    @Log(module = "部门管理", action = "删除部门", bizType = "sys_dept")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sysDeptService.delete(id);
        return Result.success();
    }
}
