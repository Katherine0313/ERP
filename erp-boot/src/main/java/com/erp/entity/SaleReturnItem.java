package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 销售退货明细，对应 sales_return_item。 */
@Data
public class SaleReturnItem {

    private Long id;
    private Long returnId;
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
    /** 电商售后明细退款金额；手工退货为空 */
    private BigDecimal sourceRefundAmount;
    private BigDecimal discountAmount;
    private String remark;
    private String deleteFlag;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
