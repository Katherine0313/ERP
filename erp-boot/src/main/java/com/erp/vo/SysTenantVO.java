package com.erp.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 租户视图。 */
@Data
public class SysTenantVO {

    private Long id;

    private String tenantCode;

    private String tenantName;

    private String contactName;

    private String contactPhone;

    private Integer userLimit;

    private LocalDateTime expireTime;

    private Integer status;

    private String remark;

    private LocalDateTime createTime;
}
