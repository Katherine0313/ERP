package com.erp.dto;

import lombok.Data;

/** 插件分页查询条件。 */
@Data
public class SysPluginQueryDTO {

    private String keyword;

    /** INSTALLED / STARTED / STOPPED */
    private String status;

    private Integer pageNum = 1;

    private Integer pageSize = 20;
}
