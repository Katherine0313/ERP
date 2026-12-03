package com.erp.service;

import com.erp.dto.AdminLoginDTO;
import com.erp.dto.AdminRegisterDTO;
import com.erp.vo.AdminLoginVO;

public interface AdminLoginService {

    /**
     * 登录，Web 与 App 共用。
     *
     * @param dto       登录请求（账号或手机号、密码、端标识）
     * @param clientIp  客户端 IP
     * @param userAgent 客户端 UA
     * @return 令牌与管理员信息
     */
    AdminLoginVO login(AdminLoginDTO dto, String clientIp, String userAgent);

    /**
     * 注册：在 admin 表新增一个管理员账号（username 即手机号）。
     *
     * @param dto 注册请求
     */
    void register(AdminRegisterDTO dto);
}
