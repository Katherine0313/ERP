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

    /** 录入单位数量：普通单据必填且大于 0；盘点单由 actualQty 推导 */
    private BigDecimal qty;

    /** 盘点实盘数量（基本单位可换算），允许 0；为空表示该行不盘 */
    @DecimalMin(value = "0", message = "实盘数量不能为负")
    private BigDecimal actualQty;

    /** 入库价 / 出库价，为空按 0；盘点单固定为 0 */
    private BigDecimal price;

    @Size(max = 255, message = "行备注不能超过255个字符")
    private String remark;
}
