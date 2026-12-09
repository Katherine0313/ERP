package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 入库/出库逐笔明细。 */
@Data
public class StockFlowDetailVO {

    private Long id;
    private String bizType;
    private String bizNo;
    private String direction;
    private Long depotId;
    private String depotName;
    private Long skuId;
    private String skuCode;
    private String productName;
    private String unitName;
    private Long qty;
    private BigDecimal price;
    private BigDecimal amount;
    private BigDecimal costPrice;
    private BigDecimal costAmount;
    private Long stockQtyAfter;
    private BigDecimal stockAmountAfter;
    private LocalDateTime bizTime;
    private String remark;
}
