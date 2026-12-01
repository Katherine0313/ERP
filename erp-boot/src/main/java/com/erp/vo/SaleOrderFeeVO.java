package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 订单费用展示行。 */
@Data
public class SaleOrderFeeVO {

    private String feeType;
    private BigDecimal amount;
    private String source;
}
