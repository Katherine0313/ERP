package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 出入库汇总行。 */
@Data
public class WarehouseInOutReportVO {

    private Long skuId;
    private String skuCode;
    private String productName;
    /** 期间入库量 */
    private BigDecimal inQty;
    /** 期间出库量 */
    private BigDecimal outQty;
    /** 期末结存（实时 qty） */
    private BigDecimal endQty;
}
