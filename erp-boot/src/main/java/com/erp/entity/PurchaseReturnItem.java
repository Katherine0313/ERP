package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 采购退货明细，对应 purchase_return_item。 */
@Data
public class PurchaseReturnItem {

    private Long id;
    private Long returnId;
    private Integer lineNo;
    private Long productId;
    private Long skuId;
    private String skuCode;
    private String barCode;
    private String productName;
    private String specText;
    private Long unitId;
    private String unitName;
    private Integer ratio;
    private Long qty;
    private Long baseQty;
    /** 不含税退货单价 */
    private BigDecimal price;
    /** 不含税金额 */
    private BigDecimal amount;
    private BigDecimal taxRate;
    private String includeTax;
    private BigDecimal taxAmount;
    private BigDecimal taxTotalAmount;
    /** 审核后回填：结转成本单价 */
    private BigDecimal costPrice;
    /** 审核后回填：结转成本金额 */
    private BigDecimal costAmount;
    /** 原入库明细 id */
    private Long inItemId;
    private String remark;
    private LocalDateTime createTime;
}
