package com.erp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 角色新增/修改入参。 */
@Data
public class SysRoleSaveDTO {

    @NotBlank(message = "角色编码不能为空")
    @Size(max = 64, message = "角色编码不能超过64个字符")
    private String roleCode;

    @NotBlank(message = "角色名称不能为空")
    @Size(max = 64, message = "角色名称不能超过64个字符")
    private String roleName;

    /** 数据范围：1 本人 2 本部门 3 本部门及下级 4 全部 */
    private Integer dataScope;

    /** 价格屏蔽：PURCHASE/SALE/RETAIL/COST，逗号分隔 */
    private String priceScope;

    private Integer sort;

    private Integer status;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}
