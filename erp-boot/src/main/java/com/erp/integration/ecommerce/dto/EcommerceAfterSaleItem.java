package com.erp.integration.ecommerce.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 电商售后明细。 */
@Data
public class EcommerceAfterSaleItem {

    private Long id;
    private Long orderItemId;
    private Long productId;
    private Long skuId;
    private BigDecimal quantity;
    private BigDecimal refundAmount;
    private BigDecimal insuranceFee;
}
