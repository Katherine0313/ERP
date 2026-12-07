package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 库存变更结果，用于回填单据明细成本与写流水。 */
@Data
public class StockChangeResult {

    /** 变更后结存数量 */
    private BigDecimal qtyAfter;
    /** 变更后结存金额 */
    private BigDecimal amountAfter;
    /** 变更后移动加权成本价 */
    private BigDecimal avgCost;
    /** 本次结转/入账成本单价 */
    private BigDecimal costPrice;
    /** 本次结转/入账成本金额 */
    private BigDecimal costAmount;
}
