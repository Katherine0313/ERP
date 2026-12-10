package com.erp.controller;

import com.erp.annotation.Log;
import com.erp.annotation.RequiresPermission;
import com.erp.common.result.Result;
import com.erp.dto.SysConfigSaveDTO;
import com.erp.helper.SysConfigCache;
import com.erp.service.SysConfigService;
import com.erp.vo.SysConfigVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 系统管理-配置接口。
 *
 * <p>系统配置与平台配置共用一张 sys_config，用 config_group 区分，因此分成两组路径。
 */
@Tag(name = "系统管理-配置", description = "系统配置与平台配置")
@RequestMapping("/api/admin/system")
@RestController
public class SysConfigController {

    @Resource
    private SysConfigService sysConfigService;

    @Operation(summary = "系统配置列表")
    @RequiresPermission("system:config:list")
    @GetMapping("/config/list")
    public Result<List<SysConfigVO>> systemConfigs() {
        return Result.success(sysConfigService.list(SysConfigCache.GROUP_SYSTEM));
    }

    @Operation(summary = "保存系统配置")
    @RequiresPermission("system:config:edit")
    @Log(module = "系统配置", action = "保存系统配置", bizType = "sys_config")
    @PutMapping("/config")
    public Result<Void> saveSystemConfigs(@RequestBody List<SysConfigSaveDTO> items) {
        sysConfigService.save(items);
        return Result.success();
    }

    @Operation(summary = "平台配置列表")
    @RequiresPermission("system:platform:list")
    @GetMapping("/platform/list")
    public Result<List<SysConfigVO>> platformConfigs() {
        return Result.success(sysConfigService.list(SysConfigCache.GROUP_PLATFORM));
    }

    @Operation(summary = "保存平台配置")
    @RequiresPermission("system:platform:edit")
    @Log(module = "平台配置", action = "保存平台配置", bizType = "sys_config")
    @PutMapping("/platform")
    public Result<Void> savePlatformConfigs(@RequestBody List<SysConfigSaveDTO> items) {
        sysConfigService.save(items);
        return Result.success();
    }
}
