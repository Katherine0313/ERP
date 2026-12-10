package com.erp.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 操作日志视图。 */
@Data
public class SysOperationLogVO {

    private Long id;

    private String module;

    private String action;

    private String bizType;

    private Long bizId;

    private String bizNo;

    private String method;

    private String uri;

    private String requestParam;

    private Long durationMs;

    private Integer status;

    private String errorMsg;

    private Long operatorId;

    private String operatorName;

    private String ip;

    private LocalDateTime createTime;
}
