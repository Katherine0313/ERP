package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 零售单明细行。 */
@Data
public class RetailOrderItemVO {

    private Long id;
    private Long orderId;
    private Integer lineNo;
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
    private BigDecimal price;
    private BigDecimal amount;
    private BigDecimal discountAmount;
    private BigDecimal costPrice;
    private BigDecimal costAmount;
    private String remark;
}
