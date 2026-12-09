package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 采购取价结果。 */
@Data
public class PurchasePriceVO {

    private Long skuId;
    private Long unitId;
    /** 含税或不含税单价，由 includeTax 标识 */
    private BigDecimal price;
    private BigDecimal taxRate;
    /** 1含税价 0不含税价 */
    private String includeTax;
    /** 1通用采购价 7供应商价 COST商品成本价 */
    private String priceType;
}
