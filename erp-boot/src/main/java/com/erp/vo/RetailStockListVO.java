package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 零售库存列表行。 */
@Data
public class RetailStockListVO {

    private Long skuId;
    private String skuCode;
    private String barCode;
    private String productName;
    private String specText;
    private BigDecimal qty;
    private BigDecimal amount;
    private BigDecimal avgCost;
}
