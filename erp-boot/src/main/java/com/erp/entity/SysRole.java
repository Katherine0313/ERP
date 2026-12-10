package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 角色，对应 sys_role。data_scope 是数据范围，price_scope 是价格屏蔽。 */
@Data
public class SysRole {

    private Long id;

    private Long tenantId;

    /** 角色编码，如 SUPER_ADMIN */
    private String roleCode;

    /** 角色名称 */
    private String roleName;

    /** 数据范围：1 本人 2 本部门 3 本部门及下级 4 全部 */
    private Integer dataScope;

    /** 价格屏蔽：PURCHASE/SALE/RETAIL/COST，逗号分隔，空=全部可见 */
    private String priceScope;

    private Integer sort;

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
