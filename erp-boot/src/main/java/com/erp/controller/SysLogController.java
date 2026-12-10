package com.erp.controller;

import com.erp.annotation.RequiresPermission;
import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.SysLogQueryDTO;
import com.erp.service.SysLogService;
import com.erp.vo.SysLoginLogVO;
import com.erp.vo.SysOperationLogVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 系统管理-日志管理接口。 */
@Tag(name = "系统管理-日志", description = "操作日志与登录日志")
@RequestMapping("/api/admin/system/log")
@RestController
public class SysLogController {

    @Resource
    private SysLogService sysLogService;

    @Operation(summary = "操作日志分页")
    @RequiresPermission("system:log:list")
    @GetMapping("/operation/page")
    public Result<PageResult<SysOperationLogVO>> operationPage(SysLogQueryDTO query) {
        return Result.success(sysLogService.operationPage(query));
    }

    @Operation(summary = "登录日志分页")
    @RequiresPermission("system:log:list")
    @GetMapping("/login/page")
    public Result<PageResult<SysLoginLogVO>> loginPage(SysLogQueryDTO query) {
        return Result.success(sysLogService.loginPage(query));
    }
}
