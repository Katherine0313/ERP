package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 请购单主表，对应 purchase_requisition。 */
@Data
public class PurchaseRequisition {

    private Long id;
    /** QGD + yyyyMMdd + 6位序列 */
    private String requisitionNo;
    private String deptName;
    private Long applyBy;
    private String applyName;
    private LocalDateTime bizDate;
    private LocalDateTime expectDate;
    /** 0草稿 1已审核 2已作废 */
    private String status;
    /** 转单进度：0未转 1部分 2全部 */
    private String transferStatus;
    private Long totalQty;
    private BigDecimal totalAmount;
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
    private List<PurchaseRequisitionItem> items;
}
