package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 租户，对应 sys_tenant。
 *
 * <p>一期只做档案与状态（开通/禁用/到期），不做数据隔离。
 */
@Data
public class SysTenant {

    private Long id;

    /** 租户编码 */
    private String tenantCode;

    /** 租户名称 */
    private String tenantName;

    private String contactName;

    private String contactPhone;

    /** 用户数上限，0 表示不限 */
    private Integer userLimit;

    /** 到期时间，空表示永久 */
    private LocalDateTime expireTime;

    /** 状态：1 正常 0 禁用 */
    private Integer status;

    private String remark;

    private String deleteFlag;

    private String deletedToken;

    private Long createdBy;

    private Long updatedBy;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
