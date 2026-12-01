package com.erp.integration.ecommerce.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class EcommerceOrderItem {

    private Long id;
    private Long productId;
    private Long skuId;
    private String skuCode;
    private String specJson;
    private String productName;
    private BigDecimal salesPrice;
    private BigDecimal originalPrice;
    private BigDecimal quantity;
    private BigDecimal subTotal;
    private BigDecimal discountAmount;
    private BigDecimal insuranceFee;
    private String afterSaleStatus;
}
