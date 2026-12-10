package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 插件登记，对应 sys_plugin。
 *
 * <p>一期只登记元数据与状态，不做热加载（引入 PF4J 成本高）。
 */
@Data
public class SysPlugin {

    private Long id;

    /** 插件唯一标识 */
    private String pluginKey;

    /** 插件名称 */
    private String pluginName;

    private String version;

    /** jar 相对路径 */
    private String jarPath;

    /** 状态：INSTALLED / STARTED / STOPPED */
    private String status;

    private LocalDateTime installTime;

    private String remark;

    private String deleteFlag;

    private String deletedToken;

    private Long createdBy;

    private Long updatedBy;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
