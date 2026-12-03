package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 零售操作日志，对应 retail_operation_log。 */
@Data
public class RetailOperationLog {

    private Long id;
    private Long orderId;
    /** 目前只有 PRICE_CHANGE */
    private String opType;
    private Long skuId;
    /** 系统零售价 */
    private BigDecimal originPrice;
    /** 实际成交价 */
    private BigDecimal newPrice;
    private Long operatorId;
    private String operatorName;
    private LocalDateTime opTime;
}
