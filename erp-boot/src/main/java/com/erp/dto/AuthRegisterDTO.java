package com.erp.dto;

import lombok.Data;

/**
 * 注册请求体（App 企业注册）。
 */
@Data
public class AdminRegisterDTO {

    /** 手机号，注册后同时作为登录账号 */
    private String phone;

    /** 密码，明文存储 */
    private String password;

    /** 企业名称，必填 */
    private String enterpriseName;

    /** 姓名，选填 */
    private String name;
}
