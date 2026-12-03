package com.erp.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 商品类目新增/修改入参。
 */
@Data
public class ProductCategoryDTO {

    /** 上级类目id，0为顶级 */
    private Long parentId;

    /** 类目名称 */
    @NotBlank(message = "类目名称不能为空")
    @Size(max = 50, message = "类目名称不能超过50个字符")
    private String name;

    /** 类目编号 */
    @Size(max = 100, message = "类目编号不能超过100个字符")
    private String serialNo;

    /** 显示顺序：留空自动排到同级末尾，填写则同级内不能重复 */
    @Min(value = 0, message = "排序值不能小于0")
    private Integer sort;

    /** 备注 */
    @Size(max = 1024, message = "备注不能超过1024个字符")
    private String remark;
}
