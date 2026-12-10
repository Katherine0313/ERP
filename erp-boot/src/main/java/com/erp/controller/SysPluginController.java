package com.erp.controller;

import com.erp.annotation.Log;
import com.erp.annotation.RequiresPermission;
import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.SysPluginQueryDTO;
import com.erp.service.SysPluginService;
import com.erp.vo.SysPluginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 系统管理-插件管理接口。 */
@Tag(name = "系统管理-插件", description = "插件登记与启停")
@RequestMapping("/api/admin/system/plugin")
@RestController
public class SysPluginController {

    @Resource
    private SysPluginService sysPluginService;

    @Operation(summary = "插件分页")
    @RequiresPermission("system:plugin:list")
    @GetMapping("/page")
    public Result<PageResult<SysPluginVO>> page(SysPluginQueryDTO query) {
        return Result.success(sysPluginService.page(query));
    }

    @Operation(summary = "启动/停止插件")
    @RequiresPermission("system:plugin:start")
    @Log(module = "插件管理", action = "切换插件状态", bizType = "sys_plugin")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam String status) {
        sysPluginService.updateStatus(id, status);
        return Result.success();
    }

    @Operation(summary = "卸载插件（软删除）")
    @RequiresPermission("system:plugin:uninstall")
    @Log(module = "插件管理", action = "卸载插件", bizType = "sys_plugin")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sysPluginService.delete(id);
        return Result.success();
    }
}
