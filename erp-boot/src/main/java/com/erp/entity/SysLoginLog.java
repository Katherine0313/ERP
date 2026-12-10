package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 登录日志，对应 sys_login_log。不可变，无软删。 */
@Data
public class SysLoginLog {

    private Long id;

    /** 登录账号 */
    private String username;

    /** 用户 id，登录失败时为空 */
    private Long userId;

    /** 端：WEB / APP */
    private String loginType;

    /** 结果：0 成功 1 失败 */
    private Integer status;

    /** 提示信息 */
    private String msg;

    private String ip;

    private String userAgent;

    private LocalDateTime loginTime;
}
