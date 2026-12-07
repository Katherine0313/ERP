package com.erp.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 仓库列表行与下拉选项。 */
@Data
public class DepotVO {

    private Long id;
    private String depotCode;
    private String depotName;
    private String depotType;
    private String address;
    private String principal;
    private String phone;
    private Boolean isDefault;
    private Boolean enabled;
    private Integer sort;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
