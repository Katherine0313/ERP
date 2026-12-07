package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 仓库/门店档案，对应 basic_depot。 */
@Data
public class Depot {

    private Long id;
    private Long tenantId;
    private String depotCode;
    private String depotName;
    /** WAREHOUSE 仓库 / STORE 门店 / VIRTUAL 虚拟仓 */
    private String depotType;
    private String address;
    private String principal;
    private String phone;
    /** 是否默认仓，全库只允许一条为 true */
    private Boolean isDefault;
    private Boolean enabled;
    private Integer sort;
    private String remark;
    private String deleteFlag;
    private String deletedToken;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
