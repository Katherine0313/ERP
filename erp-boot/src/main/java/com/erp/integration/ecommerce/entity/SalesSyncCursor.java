package com.erp.integration.ecommerce.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SalesSyncCursor {

    private Long id;
    private String sourceSystem;
    private LocalDateTime cursorUpdatedAt;
    private Long cursorId;
    private LocalDateTime updateTime;
}
