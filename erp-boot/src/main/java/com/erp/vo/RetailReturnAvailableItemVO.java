package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 可退明细行（原单行 + 已售/已退/可退）。 */
@Data
public class RetailReturnAvailableItemVO {

    private Long sourceItemId;
    private Long productId;
    private Long skuId;
    private String skuCode;
    private String barCode;
    private String productName;
    private String specText;
    /** 原销售单位 */
    private Long unitId;
    private String unitName;
    private BigDecimal ratio;
    /** 原销售数量（录入单位） */
    private BigDecimal soldQty;
    /** 原销售基本数量 */
    private BigDecimal soldBaseQty;
    /** 行实付单价（= amount/baseQty） */
    private BigDecimal netPrice;
    /** 行原实付金额（已扣行优惠） */
    private BigDecimal sourceAmount;
    /** 其它已审核退货基本数量（本次编辑时不含本单） */
    private BigDecimal returnedBaseQty;
    /** 可退基本数量 = soldBaseQty - returnedBaseQty */
    private BigDecimal returnableBaseQty;
    /** 可退数量（录入单位） */
    private BigDecimal returnableQty;
    /** 已退实退金额合计 */
    private BigDecimal returnedRefundAmount;
}
