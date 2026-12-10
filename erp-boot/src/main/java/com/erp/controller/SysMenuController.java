package com.erp.controller;

import com.erp.annotation.Log;
import com.erp.annotation.RequiresPermission;
import com.erp.common.result.Result;
import com.erp.dto.SysMenuQueryDTO;
import com.erp.dto.SysMenuSaveDTO;
import com.erp.service.SysMenuService;
import com.erp.vo.SysMenuVO;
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

/** 系统管理-菜单管理接口。 */
@Tag(name = "系统管理-菜单", description = "菜单树与按钮权限点")
@RequestMapping("/api/admin/system/menu")
@RestController
public class SysMenuController {

    @Resource
    private SysMenuService sysMenuService;

    @Operation(summary = "当前用户可见菜单（侧边栏数据源）")
    @GetMapping("/current-user")
    public Result<List<SysMenuVO>> currentUserMenus() {
        return Result.success(sysMenuService.currentUserMenus());
    }

    @Operation(summary = "全量菜单树（含按钮）")
    @RequiresPermission("system:menu:list")
    @GetMapping("/tree")
    public Result<List<SysMenuVO>> tree(SysMenuQueryDTO query) {
        return Result.success(sysMenuService.tree(query));
    }

    @Operation(summary = "新增菜单")
    @RequiresPermission("system:menu:add")
    @Log(module = "菜单管理", action = "新增菜单", bizType = "sys_menu")
    @PostMapping
    public Result<Void> create(@RequestBody @Valid SysMenuSaveDTO dto) {
        sysMenuService.create(dto);
        return Result.success();
    }

    @Operation(summary = "修改菜单")
    @RequiresPermission("system:menu:edit")
    @Log(module = "菜单管理", action = "修改菜单", bizType = "sys_menu")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid SysMenuSaveDTO dto) {
        sysMenuService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除菜单（软删除）")
    @RequiresPermission("system:menu:del")
    @Log(module = "菜单管理", action = "删除菜单", bizType = "sys_menu")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sysMenuService.delete(id);
        return Result.success();
    }
}
