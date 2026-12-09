package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 进销存统计行。数量为基本单位，金额区分业务金额与成本金额。 */
@Data
public class InOutStatVO {

    private Long depotId;
    private String depotName;
    private Long productId;
    private String productName;
    private Long skuId;
    private String skuCode;
    private Long categoryId;
    private String categoryName;

    /** 期初 = 期间开始前流水累计 */
    private Long openingQty;
    private BigDecimal openingAmount;

    private Long inQty;
    private Long outQty;
    /** 期末 = 期初 + 入库 - 出库 */
    private Long closingQty;
    /** 当前结存（stock.qty） */
    private Long currentQty;
    /** 当前结存 - 期末，非 0 表示存在流水之前的历史结存 */
    private Long diffQty;

    private BigDecimal inAmount;
    private BigDecimal outAmount;
    private BigDecimal closingAmount;
    private BigDecimal currentAmount;
    private BigDecimal diffAmount;

    private BigDecimal inCostAmount;
    private BigDecimal outCostAmount;
}
