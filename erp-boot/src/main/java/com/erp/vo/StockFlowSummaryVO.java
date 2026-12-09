package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 入库/出库汇总行，按仓库 × SKU 聚合。 */
@Data
public class StockFlowSummaryVO {

    private Long depotId;
    private String depotName;
    private Long skuId;
    private String skuCode;
    private String productName;
    private String categoryName;
    private Long qty;
    private BigDecimal amount;
    private BigDecimal costAmount;
    private Integer billCount;
    private LocalDateTime lastBizTime;
}
