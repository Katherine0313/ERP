package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 零售单改价记录。 */
@Data
public class RetailPriceChangeLogVO {

    private Long skuId;
    private String skuCode;
    private String productName;
    private BigDecimal originPrice;
    private BigDecimal newPrice;
    private String operatorName;
    private LocalDateTime opTime;
}
