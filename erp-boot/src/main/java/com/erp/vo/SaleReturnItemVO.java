package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 销售退货明细行。 */
@Data
public class SaleReturnItemVO {

    private Long id;
    private Integer lineNo;
    private Long sourceItemId;
    private Long productId;
    private Long skuId;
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
    private BigDecimal sourceRefundAmount;
    private BigDecimal discountAmount;
    private String remark;
}
