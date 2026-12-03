package com.erp.controller;

import com.erp.common.result.Result;
import com.erp.dto.AdminLoginDTO;
import com.erp.dto.AdminRegisterDTO;
import com.erp.service.AdminLoginService;
import com.erp.vo.AdminLoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：登录 / 注册。
 *
 * <p>Web 管理系统与 App 共用同一套账号体系，登录逻辑只此一份，
 * 端差异通过请求体中的 platform（web / app）标识。
 */
@Tag(name = "认证", description = "登录 / 注册，Web 与 App 共用")
@RequestMapping("/api/auth")
@RestController
public class AuthController {

    private final AdminLoginService adminLoginService;

    public AuthController(AdminLoginService adminLoginService) {
        this.adminLoginService = adminLoginService;
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public Result<AdminLoginVO> login(@RequestBody AdminLoginDTO dto, HttpServletRequest request) {
        return Result.success(adminLoginService.login(dto, resolveClientIp(request),
                request.getHeader("User-Agent")));
    }

    @Operation(summary = "注册")
    @PostMapping("/register")
    public Result<Void> register(@RequestBody AdminRegisterDTO dto) {
        adminLoginService.register(dto);
        return Result.success();
    }

    /** 取客户端 IP：优先取代理透传的 X-Forwarded-For 第一段 */
    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }
}
