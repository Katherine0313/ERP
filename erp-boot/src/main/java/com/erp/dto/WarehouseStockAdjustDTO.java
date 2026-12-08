package com.erp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 仓储手工库存调整（设定目标数量）。 */
@Data
public class WarehouseStockAdjustDTO {

    private Long depotId;

    @NotNull(message = "商品 SKU 不能为空")
    private Long skuId;

    @NotNull(message = "调整后数量不能为空")
    @DecimalMin(value = "0", message = "调整后数量不能为负")
    private BigDecimal targetQty;

    /** 调整原因，写入流水备注 */
    private String reason;
}
