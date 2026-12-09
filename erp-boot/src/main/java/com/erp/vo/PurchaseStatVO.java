package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 采购统计行，按供应商 × SKU 聚合，退货冲减。 */
@Data
public class PurchaseStatVO {

    private Long supplierId;
    private String supplierName;
    private Long categoryId;
    private String categoryName;
    private Long productId;
    private String productName;
    private Long skuId;
    private String skuCode;

    private Long inQty;
    private BigDecimal inAmount;
    private BigDecimal inTaxAmount;
    private Long returnQty;
    private BigDecimal returnAmount;
    private Long netQty;
    private BigDecimal netAmount;
    private Integer inBillCount;
}
