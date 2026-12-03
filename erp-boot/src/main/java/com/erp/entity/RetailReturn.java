package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 零售退货单，对应 retail_return。 */
@Data
public class RetailReturn {

    private Long id;
    private String returnNo;
    /** 原零售单 id，无原单为空 */
    private Long sourceOrderId;
    /** 原零售单号快照 */
    private String sourceOrderNo;
    /** ORDER 原单退货 / NONE 无原单（本期只做 ORDER） */
    private String sourceType;
    private LocalDateTime bizDate;
    /** 门店/仓库 id，本期固定 0 */
    private Long depotId;
    private Long memberId;
    private String memberName;
    private Long salerId;
    private String salerName;
    /** CASH/WECHAT/ALIPAY/CARD/MEMBER */
    private String refundMethod;
    private String refundNo;
    /** 实退金额 */
    private BigDecimal refundAmount;
    private LocalDateTime refundTime;
    /** 退货总数量（基本单位） */
    private BigDecimal totalQty;
    /** 商品应退金额 */
    private BigDecimal totalAmount;
    /** 优惠冲减金额 */
    private BigDecimal discountAmount;
    /** 成本回冲金额 */
    private BigDecimal costAmount;
    /** 0草稿 1已审核 2已作废 */
    private String status;
    private Long auditBy;
    private LocalDateTime auditTime;
    private String remark;
    private String clientRequestId;
    private String deleteFlag;
    private String deletedToken;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
