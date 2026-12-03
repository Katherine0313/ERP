package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;

/** 零售退货明细，对应 retail_return_item。 */
@Data
public class RetailReturnItem {

    private Long id;
    private Long returnId;
    private Integer lineNo;
    /** 原零售单明细 id，无原单为空 */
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
    /** 录入单位退货数量 */
    private BigDecimal qty;
    /** 基本单位退货数量 */
    private BigDecimal baseQty;
    /** 原成交单价 */
    private BigDecimal price;
    /** 行应退金额 */
    private BigDecimal amount;
    /** 行优惠冲减 */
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
    private String deleteFlag;
    private String deletedToken;
    private Long createdBy;
    private Long updatedBy;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
}
