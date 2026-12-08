package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 仓储库存流水行。 */
@Data
public class WarehouseStockFlowVO {

    private Long id;
    private String bizType;
    private Long bizId;
    private String bizNo;
    private String direction;
    private Long depotId;
    private String depotName;
    private Long skuId;
    private String skuCode;
    private String productName;
    private BigDecimal qty;
    private BigDecimal price;
    private BigDecimal amount;
    private BigDecimal costPrice;
    private BigDecimal costAmount;
    private BigDecimal stockQtyAfter;
    private BigDecimal stockAmountAfter;
    private LocalDateTime bizTime;
    private String remark;
}
