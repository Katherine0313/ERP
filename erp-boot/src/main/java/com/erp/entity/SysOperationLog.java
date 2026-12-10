package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 操作日志，对应 sys_operation_log。不可变，无软删。 */
@Data
public class SysOperationLog {

    private Long id;

    /** 模块名，如 用户管理 */
    private String module;

    /** 操作名，如 新增用户 */
    private String action;

    /** 业务类型，如 sys_user */
    private String bizType;

    /** 业务主键 */
    private Long bizId;

    /** 业务单号 */
    private String bizNo;

    /** HTTP 方法 */
    private String method;

    /** 请求路径 */
    private String uri;

    /** 请求参数摘要（敏感字段已脱敏） */
    private String requestParam;

    /** 耗时毫秒 */
    private Long durationMs;

    /** 结果：0 成功 1 失败 */
    private Integer status;

    /** 失败原因 */
    private String errorMsg;

    private Long operatorId;

    private String operatorName;

    private Long deptId;

    /** 来源 IP */
    private String ip;

    private String userAgent;

    private LocalDateTime createTime;
}
