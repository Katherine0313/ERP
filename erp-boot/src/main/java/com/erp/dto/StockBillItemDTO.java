package com.erp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 库存单据明细入参。 */
@Data
public class StockBillItemDTO {

    @NotNull(message = "商品不能为空")
    private Long skuId;

    @NotNull(message = "单位不能为空")
    private Long unitId;

    @NotNull(message = "数量不能为空")
    @DecimalMin(value = "0", inclusive = false, message = "数量必须大于0")
    private BigDecimal qty;

    /** 入库价 / 出库价，为空按 0 */
    private BigDecimal price;

    @Size(max = 255, message = "行备注不能超过255个字符")
    private String remark;
}
