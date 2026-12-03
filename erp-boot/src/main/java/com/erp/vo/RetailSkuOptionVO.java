package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 零售开单的 SKU 搜索结果。 */
@Data
public class RetailSkuOptionVO {

    private Long skuId;
    private Long productId;
    private String productNo;
    private String productName;
    private String skuCode;
    private String barCode;
    private String specText;
    /** 默认单位 */
    private Long unitId;
    private String unitName;
    private BigDecimal ratio;
    /** 基础单位零售价，前端按 ratio 换算副单位价格 */
    private BigDecimal retailPrice;
    /** 当前可用库存（基本单位） */
    private BigDecimal availableQty;
    /** 该 SKU 的可售单位 */
    private List<ProductSkuUnitVO> units;
}
