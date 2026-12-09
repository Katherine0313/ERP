package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 采购订单明细，对应 purchase_order_item。 */
@Data
public class PurchaseOrderItem {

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
    private Integer ratio;
    private Long qty;
    private Long baseQty;
    /** 不含税单价 */
    private BigDecimal price;
    /** 不含税金额 */
    private BigDecimal amount;
    private BigDecimal taxRate;
    /** 1含税价 0不含税价 */
    private String includeTax;
    private BigDecimal taxAmount;
    private BigDecimal taxTotalAmount;
    /** 已入库数量（基本单位） */
    private Long receiveQty;
    /** 剩余可入库数量，仅「可入库明细」接口返回，非表字段 */
    private Long remainingQty;
    /** 来源请购明细 id */
    private Long sourceItemId;
    private String remark;
    private LocalDateTime createTime;
}
