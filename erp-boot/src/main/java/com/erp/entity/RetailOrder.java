package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 零售出库单，对应 retail_order。 */
@Data
public class RetailOrder {

    private Long id;
    private String orderNo;
    private LocalDateTime bizDate;
    /** 门店/仓库 id，本期固定 0 */
    private Long depotId;
    /** 客户 id，散客为空 */
    private Long customerId;
    private String customerName;
    /** 订单渠道：固定 POS */
    private String channel;
    private Long memberId;
    private String memberName;
    private Long salerId;
    private String salerName;
    /** CASH/WECHAT/ALIPAY/CARD/MEMBER */
    private String payMethod;
    private String transactionNo;
    /** 商品总数量（基本单位） */
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal receivableAmount;
    private BigDecimal paidAmount;
    private BigDecimal changeAmount;
    /** 0草稿 1已审核 2已作废 */
    private String status;
    private Long auditBy;
    private LocalDateTime auditTime;
    private String remark;
    /** POS 幂等键 */
    private String clientRequestId;
    private String deleteFlag;
    private String deletedToken;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
