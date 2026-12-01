package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 源订单可退明细。 */
@Data
public class SaleReturnAvailableItemVO {

    /** 源订单明细ID */
    private Long id;
    private Integer lineNo;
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
    /** 已审核退货累计数量 */
    private BigDecimal returnedQty;
    /** 可退数量 */
    private BigDecimal availableQty;
}
