package com.erp.integration.ecommerce.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class SalesSyncReconcile {

    private Long id;
    private String sourceSystem;
    private LocalDate businessDate;
    private Integer expectedCount;
    private Integer actualCount;
    private Integer mismatchCount;
    private String detailJson;
    private String status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime createTime;
}
