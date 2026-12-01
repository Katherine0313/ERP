package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 销售订单明细，对应 sales_order_item。 */
@Data
public class SaleOrderItem {

    private Long id;
    private Long orderId;
    private Integer lineNo;
    private Long productId;
    private Long skuId;
    /** 电商订单明细ID，手工订单为空 */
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
    private String remark;
    private String deleteFlag;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
