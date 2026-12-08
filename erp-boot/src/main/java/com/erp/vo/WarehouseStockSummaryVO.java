package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 按商品跨仓汇总的库存。 */
@Data
public class WarehouseStockSummaryVO {

    private Long productId;
    private String productName;
    private BigDecimal qty;
    private BigDecimal amount;
    private BigDecimal avgCost;
}
