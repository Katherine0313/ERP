package com.erp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 库存上下限设置。 */
@Data
public class WarehouseStockPolicyDTO {

    private Long depotId;

    @NotNull(message = "商品 SKU 不能为空")
    private Long skuId;

    @DecimalMin(value = "0", message = "下限不能为负")
    private BigDecimal lowQty;

    @DecimalMin(value = "0", message = "上限不能为负")
    private BigDecimal highQty;
}
