package com.erp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 字典类型新增/修改入参。 */
@Data
public class SysDictTypeSaveDTO {

    @NotBlank(message = "字典类型编码不能为空")
    @Size(max = 64, message = "字典类型编码不能超过64个字符")
    private String dictType;

    @NotBlank(message = "字典类型名称不能为空")
    @Size(max = 64, message = "字典类型名称不能超过64个字符")
    private String dictName;

    private Integer status;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}
