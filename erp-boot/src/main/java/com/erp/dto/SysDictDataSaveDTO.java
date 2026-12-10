package com.erp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 字典项新增/修改入参。 */
@Data
public class SysDictDataSaveDTO {

    @NotBlank(message = "字典类型不能为空")
    @Size(max = 64, message = "字典类型不能超过64个字符")
    private String dictType;

    @NotBlank(message = "显示文本不能为空")
    @Size(max = 128, message = "显示文本不能超过128个字符")
    private String dictLabel;

    @NotBlank(message = "实际值不能为空")
    @Size(max = 64, message = "实际值不能超过64个字符")
    private String dictValue;

    private Integer dictSort;

    @Size(max = 64, message = "样式类不能超过64个字符")
    private String cssClass;

    @Size(max = 32, message = "回显色不能超过32个字符")
    private String listClass;

    /** 是否默认选中：1 是 0 否 */
    private Integer isDefault;

    private Integer status;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}
