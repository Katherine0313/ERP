package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 字典类型，对应 sys_dict_type。只装业务可配置的字典。 */
@Data
public class SysDictType {

    private Long id;

    /** 字典类型编码，如 supplier_category */
    private String dictType;

    /** 字典类型名称 */
    private String dictName;

    /** 状态：1 正常 0 停用 */
    private Integer status;

    private String remark;

    private String deleteFlag;

    private String deletedToken;

    private Long createdBy;

    private Long updatedBy;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
