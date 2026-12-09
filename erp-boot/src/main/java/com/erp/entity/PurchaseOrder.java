package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 采购订单主表，对应 purchase_order。 */
@Data
public class PurchaseOrder {

    private Long id;
    /** CGDD + yyyyMMdd + 6位序列 */
    private String orderNo;
    private Long supplierId;
    private String supplierName;
    private LocalDateTime bizDate;
    private LocalDateTime expectDate;
    /** 0草稿 1已审核 2已作废 */
    private String status;
    /** 入库进度：0未入库 1部分 2全部 */
    private String executeStatus;
    private Long totalQty;
    private BigDecimal totalAmount;
    private BigDecimal taxAmount;
    private BigDecimal totalTaxAmount;
    private BigDecimal discountAmount;
    private BigDecimal finalAmount;
    /** MANUAL手工 / REQUISITION请购单 */
    private String sourceType;
    private Long sourceId;
    private String sourceNo;
    private String remark;
    private String clientRequestId;
    private Long auditBy;
    private LocalDateTime auditTime;
    private String deleteFlag;
    private String deletedToken;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    /** 明细，仅详情返回 */
    private List<PurchaseOrderItem> items;
}
