package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 库存结存，对应 stock。 */
@Data
public class RetailStock {

    private Long id;
    private Long depotId;
    private Long productId;
    private Long skuId;
    private Long qty;
    private BigDecimal amount;
    /** 移动加权成本价 */
    private BigDecimal avgCost;
    private Long lowQty;
    private Long highQty;
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
