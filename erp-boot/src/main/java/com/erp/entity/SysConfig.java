package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统配置与平台配置，对应 sys_config。
 *
 * <p>用 KV 而非宽表：新增配置项只插一行数据，不改 DDL、不改实体、不改表单。
 */
@Data
public class SysConfig {

    private Long id;

    /** 分组：SYSTEM 系统配置 / PLATFORM 平台配置 */
    private String configGroup;

    /** 配置键，如 stock.allow.negative */
    private String configKey;

    /** 配置名称 */
    private String configName;

    /** 配置值 */
    private String configValue;

    /** 值类型：STRING/NUMBER/BOOLEAN/JSON */
    private String valueType;

    /** 是否加密存储：1 是 0 否 */
    private Integer isEncrypted;

    private Integer sort;

    private String remark;

    private String deleteFlag;

    private String deletedToken;

    private Long createdBy;

    private Long updatedBy;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
