package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 退货费用展示行。 */
@Data
public class SaleReturnFeeVO {

    private String feeType;
    private BigDecimal amount;
    private String source;
}
