package com.erp.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 插件视图。 */
@Data
public class SysPluginVO {

    private Long id;

    private String pluginKey;

    private String pluginName;

    private String version;

    private String jarPath;

    /** INSTALLED / STARTED / STOPPED */
    private String status;

    private LocalDateTime installTime;

    private String remark;
}
