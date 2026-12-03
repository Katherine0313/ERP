package com.erp.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 商品属性组新增/修改入参。
 */
@Data
public class ProductAttributeGroupDTO {

    /** 属性组名 */
    @NotBlank(message = "属性组名不能为空")
    @Size(max = 50, message = "属性组名不能超过50个字符")
    private String name;

    /** 排序：留空自动排到末尾，填写则不能与其他属性组重复 */
    @Min(value = 0, message = "排序值不能小于0")
    private Integer sort;

    /** 是否启用 */
    private Boolean enabled;
}
