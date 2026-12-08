package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 仓储库存结存行（仓 × SKU）。 */
@Data
public class WarehouseStockVO {

    private Long depotId;
    private String depotName;
    private Long skuId;
    private String skuCode;
    private String barCode;
    private Long productId;
    private String productName;
    private String specText;
    private String unitName;
    private BigDecimal qty;
    private BigDecimal amount;
    private BigDecimal avgCost;
    private BigDecimal lowQty;
    private BigDecimal highQty;
}
