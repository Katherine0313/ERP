package com.erp.integration.ecommerce.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 电商售后单（仅退款态）。 */
@Data
public class EcommerceAfterSale {

    private Long id;
    private String afterSaleNo;
    private String refundNo;
    private String orderNo;
    private Long orderId;
    private String afterSaleType;
    private String status;
    private BigDecimal refundAmount;
    private String refundChannel;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime refundedAt;

    private List<EcommerceAfterSaleItem> items;
}
