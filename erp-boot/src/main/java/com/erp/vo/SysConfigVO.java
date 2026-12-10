package com.erp.vo;

import lombok.Data;

/** 配置项视图。 */
@Data
public class SysConfigVO {

    private Long id;

    private String configGroup;

    private String configKey;

    private String configName;

    private String configValue;

    private String valueType;

    private Integer isEncrypted;

    private Integer sort;

    private String remark;
}
