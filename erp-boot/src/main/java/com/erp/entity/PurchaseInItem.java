package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 采购入库明细，对应 purchase_in_item。 */
@Data
public class PurchaseInItem {

    private Long id;
    private Long inId;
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
    /** 不含税入库单价 */
    private BigDecimal price;
    /** 不含税金额 */
    private BigDecimal amount;
    private BigDecimal taxRate;
    private String includeTax;
    private BigDecimal taxAmount;
    private BigDecimal taxTotalAmount;
    /** 审核后回填：本次入库成本单价 */
    private BigDecimal costPrice;
    /** 审核后回填：本次入库成本金额 */
    private BigDecimal costAmount;
    /** 来源采购订单明细 id */
    private Long orderItemId;
    /** 剩余可退数量，仅「可退明细」接口返回，非表字段 */
    private Long remainingQty;
    private String remark;
    private LocalDateTime createTime;
}
