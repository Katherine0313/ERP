package com.erp.integration.ecommerce.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class EcommerceOrder {

    private Long id;
    private String orderNo;
    private Long userId;
    private BigDecimal payAmount;
    private BigDecimal originalAmount;
    private BigDecimal discountAmount;
    private BigDecimal couponAmount;
    private String payType;
    private Integer orderStatus;
    private String remark;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String consignee;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String phone;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String region;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String detailAddress;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime payAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
    private List<EcommerceOrderItem> items;
}
