package com.erp.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 销售退货费用入参。 */
@Data
public class SaleReturnFeeDTO {

    /** FREIGHT 运费 / INSURANCE 保险费 */
    private String feeType;

    private BigDecimal amount;

    private String source;
}
