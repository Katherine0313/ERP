package com.erp.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 登录日志视图。 */
@Data
public class SysLoginLogVO {

    private Long id;

    private String username;

    private Long userId;

    private String loginType;

    private Integer status;

    private String msg;

    private String ip;

    private LocalDateTime loginTime;
}
