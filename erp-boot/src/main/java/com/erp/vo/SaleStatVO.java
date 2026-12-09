package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 销售统计行，按 SKU 聚合，退货冲减。 */
@Data
public class SaleStatVO {

    private Long categoryId;
    private String categoryName;
    private Long productId;
    private String productName;
    private Long skuId;
    private String skuCode;

    private Long saleQty;
    private BigDecimal saleAmount;
    private BigDecimal saleTaxTotal;
    private Long returnQty;
    private BigDecimal returnAmount;
    private BigDecimal returnTaxTotal;
    private Long netQty;
    private BigDecimal netAmount;
    private Integer orderCount;
}
