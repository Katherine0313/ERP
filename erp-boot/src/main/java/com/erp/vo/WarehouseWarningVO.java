package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 库存预警行。 */
@Data
public class WarehouseWarningVO {

    private Long depotId;
    private String depotName;
    private Long skuId;
    private String skuCode;
    private String productName;
    private BigDecimal qty;
    private BigDecimal lowQty;
    private BigDecimal highQty;
    /** LOW 低于下限 / HIGH 高于上限 */
    private String level;
}
