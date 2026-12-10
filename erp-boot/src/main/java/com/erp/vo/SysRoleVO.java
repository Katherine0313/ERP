package com.erp.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 角色视图。 */
@Data
public class SysRoleVO {

    private Long id;

    private String roleCode;

    private String roleName;

    /** 数据范围：1 本人 2 本部门 3 本部门及下级 4 全部 */
    private Integer dataScope;

    /** 价格屏蔽：PURCHASE/SALE/RETAIL/COST，逗号分隔 */
    private String priceScope;

    private Integer sort;

    private Integer status;

    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
