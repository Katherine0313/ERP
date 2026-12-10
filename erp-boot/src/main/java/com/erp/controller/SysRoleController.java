package com.erp.controller;

import com.erp.annotation.Log;
import com.erp.annotation.RequiresPermission;
import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.SysRoleMenuSaveDTO;
import com.erp.dto.SysRoleQueryDTO;
import com.erp.dto.SysRoleSaveDTO;
import com.erp.service.SysRoleService;
import com.erp.vo.SysRoleMenuVO;
import com.erp.vo.SysRoleVO;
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

/** 系统管理-角色管理接口。 */
@Tag(name = "系统管理-角色", description = "RBAC 角色与菜单授权")
@RequestMapping("/api/admin/system/role")
@RestController
public class SysRoleController {

    @Resource
    private SysRoleService sysRoleService;

    @Operation(summary = "角色分页")
    @RequiresPermission("system:role:list")
    @GetMapping("/page")
    public Result<PageResult<SysRoleVO>> page(SysRoleQueryDTO query) {
        return Result.success(sysRoleService.page(query));
    }

    @Operation(summary = "角色下拉（登录即可）")
    @GetMapping("/list")
    public Result<List<SysRoleVO>> listOptions() {
        return Result.success(sysRoleService.listOptions());
    }

    @Operation(summary = "新增角色")
    @RequiresPermission("system:role:add")
    @Log(module = "角色管理", action = "新增角色", bizType = "sys_role")
    @PostMapping
    public Result<Void> create(@RequestBody @Valid SysRoleSaveDTO dto) {
        sysRoleService.create(dto);
        return Result.success();
    }

    @Operation(summary = "修改角色")
    @RequiresPermission("system:role:edit")
    @Log(module = "角色管理", action = "修改角色", bizType = "sys_role")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid SysRoleSaveDTO dto) {
        sysRoleService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除角色（软删除）")
    @RequiresPermission("system:role:del")
    @Log(module = "角色管理", action = "删除角色", bizType = "sys_role")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sysRoleService.delete(id);
        return Result.success();
    }

    @Operation(summary = "角色授权菜单面板")
    @RequiresPermission("system:role:list")
    @GetMapping("/{id}/menu-tree")
    public Result<SysRoleMenuVO> menuTree(@PathVariable Long id) {
        return Result.success(sysRoleService.menuTree(id));
    }

    @Operation(summary = "保存角色菜单授权")
    @RequiresPermission("system:role:assignMenu")
    @Log(module = "角色管理", action = "分配菜单", bizType = "sys_role")
    @PutMapping("/{id}/menu")
    public Result<Void> saveMenus(@PathVariable Long id, @RequestBody SysRoleMenuSaveDTO dto) {
        sysRoleService.saveMenus(id, dto.getMenuIds());
        return Result.success();
    }
}
