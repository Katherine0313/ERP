package com.erp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 收支类别新增/修改入参。 */
@Data
public class FinanceInoutItemSaveDTO {

    @NotBlank(message = "类别名称不能为空")
    @Size(max = 64, message = "类别名称不能超过64个字符")
    private String itemName;

    @NotBlank(message = "收支方向不能为空")
    private String direction;

    private String status;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}
