package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 采购退货单主表，对应 purchase_return。 */
@Data
public class PurchaseReturn {

    private Long id;
    /** CGTH + yyyyMMdd + 6位序列 */
    private String returnNo;
    private Long supplierId;
    private String supplierName;
    private Long inId;
    private String inNo;
    private LocalDateTime bizDate;
    private Long depotId;
    /** 仓库名称，联表带出的展示字段 */
    private String depotName;
    /** 0草稿 1已审核 2已作废 */
    private String status;
    private Long totalQty;
    private BigDecimal totalAmount;
    private BigDecimal taxAmount;
    private BigDecimal totalTaxAmount;
    private BigDecimal discountAmount;
    private BigDecimal finalAmount;
    /** MANUAL手工 / IN采购入库 */
    private String sourceType;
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
    private List<PurchaseReturnItem> items;
}
