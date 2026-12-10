package com.erp.dto;

import lombok.Data;

/** 配置项保存入参：批量保存时只允许改值。 */
@Data
public class SysConfigSaveDTO {

    private Long id;

    private String configValue;
}
