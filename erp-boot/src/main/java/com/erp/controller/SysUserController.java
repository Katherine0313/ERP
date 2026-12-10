package com.erp.controller;

import com.erp.annotation.Log;
import com.erp.annotation.RequiresPermission;
import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.SysUserQueryDTO;
import com.erp.dto.SysUserResetPwdDTO;
import com.erp.dto.SysUserSaveDTO;
import com.erp.service.SysUserService;
import com.erp.vo.CurrentUserVO;
import com.erp.vo.SysUserVO;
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

/** 系统管理-用户管理接口。 */
@Tag(name = "系统管理-用户", description = "账号与角色分配")
@RequestMapping("/api/admin/system/user")
@RestController
public class SysUserController {

    @Resource
    private SysUserService sysUserService;

    @Operation(summary = "当前登录用户信息（含权限与菜单）")
    @GetMapping("/current")
    public Result<CurrentUserVO> current() {
        return Result.success(sysUserService.currentUser());
    }

    @Operation(summary = "用户分页")
    @RequiresPermission("system:user:list")
    @GetMapping("/page")
    public Result<PageResult<SysUserVO>> page(SysUserQueryDTO query) {
        return Result.success(sysUserService.page(query));
    }

    @Operation(summary = "用户详情")
    @RequiresPermission("system:user:list")
    @GetMapping("/{id}")
    public Result<SysUserVO> detail(@PathVariable Long id) {
        return Result.success(sysUserService.detail(id));
    }

    @Operation(summary = "新增用户")
    @RequiresPermission("system:user:add")
    @Log(module = "用户管理", action = "新增用户", bizType = "sys_user")
    @PostMapping
    public Result<Long> create(@RequestBody @Valid SysUserSaveDTO dto) {
        return Result.success(sysUserService.create(dto));
    }

    @Operation(summary = "修改用户")
    @RequiresPermission("system:user:edit")
    @Log(module = "用户管理", action = "修改用户", bizType = "sys_user")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid SysUserSaveDTO dto) {
        sysUserService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "启用/停用用户")
    @RequiresPermission("system:user:edit")
    @Log(module = "用户管理", action = "启用停用用户", bizType = "sys_user")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        sysUserService.updateStatus(id, status);
        return Result.success();
    }

    @Operation(summary = "重置密码")
    @RequiresPermission("system:user:resetPwd")
    @Log(module = "用户管理", action = "重置密码", bizType = "sys_user", saveParam = false)
    @PutMapping("/{id}/password")
    public Result<Void> resetPassword(@PathVariable Long id, @RequestBody @Valid SysUserResetPwdDTO dto) {
        sysUserService.resetPassword(id, dto.getPassword());
        return Result.success();
    }

    @Operation(summary = "删除用户（软删除）")
    @RequiresPermission("system:user:del")
    @Log(module = "用户管理", action = "删除用户", bizType = "sys_user")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sysUserService.delete(id);
        return Result.success();
    }
}
