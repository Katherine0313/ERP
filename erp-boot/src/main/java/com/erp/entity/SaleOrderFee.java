package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 销售订单费用明细，对应 sales_order_fee。 */
@Data
public class SaleOrderFee {

    private Long id;
    private Long orderId;
    /** FREIGHT 运费 / INSURANCE 保险费 */
    private String feeType;
    private BigDecimal amount;
    /** 费用来源，如 ECOMMERCE；手工订单为空 */
    private String source;
    private LocalDateTime createTime;
}
