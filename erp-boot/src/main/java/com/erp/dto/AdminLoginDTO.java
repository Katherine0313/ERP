package com.erp.dto;

import lombok.Data;

/**
 * 登录请求体，Web 与 App 共用。
 */
@Data
public class AdminLoginDTO {

    /** 登录账号：用户名或手机号 */
    private String account;

    /** 密码，明文比对 */
    private String password;

    /** 端标识：web / app，为空按 web 处理 */
    private String platform;
}
