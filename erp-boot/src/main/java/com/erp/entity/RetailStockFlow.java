package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 零售库存流水，对应 retail_stock_flow。 */
@Data
public class RetailStockFlow {

    private Long id;
    /** RETAIL_SALE/RETAIL_RETURN/RETAIL_RETURN_REVERSE/OPENING/ADJUST */
    private String bizType;
    private Long bizId;
    private String bizNo;
    /** IN入库 OUT出库 */
    private String direction;
    private Long depotId;
    private Long productId;
    private Long skuId;
    /** 变动数量（基本单位，正数） */
    private BigDecimal qty;
    private BigDecimal price;
    private BigDecimal amount;
    private BigDecimal costPrice;
    private BigDecimal costAmount;
    private BigDecimal stockQtyAfter;
    private BigDecimal stockAmountAfter;
    private LocalDateTime bizTime;
    private String remark;
    private String deleteFlag;
    private LocalDateTime createTime;
}
