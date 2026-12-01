package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 销售取价结果，price 已统一为不含税单价。 */
@Data
public class SalePriceVO {

    private Long skuId;
    private Long unitId;
    private BigDecimal price;
    private BigDecimal taxRate;
    private String includeTax;
    private String priceType;
}
