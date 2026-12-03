package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 已审核退货按原单行聚合结果。 */
@Data
public class RetailReturnSourceQtyVO {

    private Long sourceItemId;
    /** 基本单位退货数量合计 */
    private BigDecimal qty;
}
