package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 零售退货明细行。 */
@Data
public class RetailReturnItemVO {

    private Long id;
    private Long returnId;
    private Integer lineNo;
    private Long sourceItemId;
    private Long productId;
    private Long skuId;
    private String skuCode;
    private String barCode;
    private String productName;
    private String specText;
    private Long unitId;
    private String unitName;
    private BigDecimal ratio;
    private BigDecimal qty;
    private BigDecimal baseQty;
    /** 原成交单价 */
    private BigDecimal price;
    private BigDecimal amount;
    private BigDecimal discountAmount;
    private BigDecimal taxRate;
    private String includeTax;
    private BigDecimal taxAmount;
    private BigDecimal taxTotalAmount;
    /** 按行分摊实退金额 */
    private BigDecimal refundAmount;
    private BigDecimal costPrice;
    private BigDecimal costAmount;
    private String remark;
}
