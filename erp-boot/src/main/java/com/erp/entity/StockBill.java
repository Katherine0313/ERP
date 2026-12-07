package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 库存单据主表，对应 stock_bill。批次③只使用入库单与出库单。 */
@Data
public class StockBill {

    private Long id;
    /** RK/CK + yyyyMMdd + 6位序列 */
    private String billNo;
    /** PURCHASE_IN / OTHER_IN / OTHER_OUT */
    private String billType;
    private LocalDateTime bizDate;
    /** 入库仓或出库仓 */
    private Long depotId;
    /** 调入仓，仅调拨单使用 */
    private Long toDepotId;
    /** 对方名称快照 */
    private String partnerName;
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private BigDecimal totalCostAmount;
    /** 0草稿 1已审核 2已作废 */
    private String status;
    private Long auditBy;
    private LocalDateTime auditTime;
    private String sourceType;
    private Long sourceId;
    private String sourceNo;
    private String remark;
    /** 前端提交幂等键 */
    private String clientRequestId;
    private String deleteFlag;
    private String deletedToken;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
