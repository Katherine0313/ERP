package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 销售退货费用，对应 sales_return_fee。 */
@Data
public class SaleReturnFee {

    private Long id;
    private Long returnId;
    /** FREIGHT 运费 / INSURANCE 保险费 */
    private String feeType;
    private BigDecimal amount;
    /** 费用来源，如 ECOMMERCE */
    private String source;
    private LocalDateTime createTime;
}
