package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 销售订单明细行。 */
@Data
public class SaleOrderItemVO {

    private Long id;
    private Integer lineNo;
    private Long productId;
    private Long skuId;
    private Long externalItemId;
    private Long unitId;
    private String unitName;
    private String productName;
    private String specText;
    private BigDecimal qty;
    private BigDecimal baseQty;
    private BigDecimal price;
    private BigDecimal amount;
    private BigDecimal taxRate;
    private String includeTax;
    private BigDecimal taxAmount;
    private BigDecimal taxTotalAmount;
    /** 已审核销售出库单累计出库数量（基本单位） */
    private BigDecimal outBaseQty;
    private String remark;
}
