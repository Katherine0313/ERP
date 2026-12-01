package com.erp.dto;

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
    private Integer sort;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}
