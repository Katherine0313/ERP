package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 零售库存流水行。 */
@Data
public class RetailStockFlowVO {

    private Long id;
    private String bizType;
    private Long bizId;
    private String bizNo;
    /** IN入库 OUT出库 */
    private String direction;
    private Long skuId;
    private String skuCode;
    private String productName;
    private BigDecimal qty;
    private BigDecimal price;
    private BigDecimal amount;
    private BigDecimal stockQtyAfter;
    private BigDecimal stockAmountAfter;
    private LocalDateTime bizTime;
    private String remark;
}
