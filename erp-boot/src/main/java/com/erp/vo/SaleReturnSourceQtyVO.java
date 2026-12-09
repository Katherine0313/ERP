package com.erp.vo;

import lombok.Data;


/** 按源订单明细汇总的已退数量。 */
@Data
public class SaleReturnSourceQtyVO {

    private Long sourceItemId;
    private Long qty;
}
