package com.erp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 零售单明细入参。 */
@Data
public class RetailOrderItemDTO {

    @NotNull(message = "商品不能为空")
    private Long skuId;

    @NotNull(message = "单位不能为空")
    private Long unitId;

    @NotNull(message = "数量不能为空")
    @DecimalMin(value = "0", inclusive = false, message = "数量必须大于0")
    private BigDecimal qty;

    /** 成交单价；不传则取零售价 */
    private BigDecimal price;

    /** 行优惠金额 */
    private BigDecimal discountAmount;

    @Size(max = 255, message = "行备注不能超过255个字符")
    private String remark;
}
