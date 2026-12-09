package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 零售库存查询结果。 */
@Data
public class RetailStockVO {

    private Long depotId;
    private Long skuId;
    private Long qty;
    private BigDecimal amount;
    private BigDecimal avgCost;
}
