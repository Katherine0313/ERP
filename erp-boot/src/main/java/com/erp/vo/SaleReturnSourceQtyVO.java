package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 按源订单明细汇总的已退数量。 */
@Data
public class SaleReturnSourceQtyVO {

    private Long sourceItemId;
    private BigDecimal qty;
}
