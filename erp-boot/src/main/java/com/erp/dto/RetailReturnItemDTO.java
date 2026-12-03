package com.erp.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

/** 零售退货明细行入参。 */
@Data
public class RetailReturnItemDTO {

    /** 原零售单明细；有原单退货必填，无原单退货为空 */
    private Long sourceItemId;

    /** SKU；无原单退货必填 */
    private Long skuId;

    @NotNull(message = "退货单位不能为空")
    private Long unitId;

    @NotNull(message = "数量不能为空")
    @Positive(message = "数量必须大于0")
    private BigDecimal qty;

    private String remark;
}
