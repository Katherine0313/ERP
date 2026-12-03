package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 零售库存，对应 retail_stock。 */
@Data
public class RetailStock {

    private Long id;
    private Long depotId;
    private Long productId;
    private Long skuId;
    private BigDecimal qty;
    private BigDecimal amount;
    /** 移动加权成本价 */
    private BigDecimal avgCost;
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
