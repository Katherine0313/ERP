package com.erp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 部门新增/修改入参。 */
@Data
public class SysDeptSaveDTO {

    /** 上级部门 id，0 表示根 */
    private Long parentId;

    @NotBlank(message = "部门编码不能为空")
    @Size(max = 32, message = "部门编码不能超过32个字符")
    private String deptCode;

    @NotBlank(message = "部门名称不能为空")
    @Size(max = 64, message = "部门名称不能超过64个字符")
    private String deptName;

    @Size(max = 32, message = "负责人不能超过32个字符")
    private String leader;

    @Size(max = 20, message = "联系电话不能超过20个字符")
    private String phone;

    private Integer sort;

    private Integer status;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}
