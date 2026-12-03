package com.erp.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 销售员新增/修改入参。 */
@Data
public class BasicSalerSaveDTO {

    @NotBlank(message = "销售员姓名不能为空")
    @Size(max = 50, message = "销售员姓名不能超过50个字符")
    private String name;

    @Size(max = 30, message = "手机号不能超过30个字符")
    private String mobile;

    @Size(max = 100, message = "邮箱不能超过100个字符")
    private String email;

    private Boolean enabled;
    /** 排序：留空自动排到末尾，填写则不能与其他销售员重复 */
    @Min(value = 0, message = "排序值不能小于0")
    private Integer sort;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}
