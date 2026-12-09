package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 请购单明细，对应 purchase_requisition_item。 */
@Data
public class PurchaseRequisitionItem {

    private Long id;
    private Long requisitionId;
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
    private BigDecimal suggestPrice;
    private BigDecimal amount;
    /** 已转采购订单数量（基本单位） */
    private Long orderedQty;
    private String remark;
    private LocalDateTime createTime;
}
