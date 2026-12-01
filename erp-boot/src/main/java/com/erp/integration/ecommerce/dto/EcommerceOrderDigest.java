package com.erp.integration.ecommerce.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class EcommerceOrderDigest {

    private Long id;
    private String orderNo;
    private Integer orderStatus;
    private BigDecimal payAmount;
    private BigDecimal originalAmount;
    private BigDecimal discountAmount;
    private BigDecimal insuranceTotal;
    private Integer itemCount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
