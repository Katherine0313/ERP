package com.erp.integration.ecommerce.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SalesExternalOrder {

    private Long id;
    private String sourceSystem;
    private String sourceOrderId;
    private String sourceOrderNo;
    private Long erpOrderId;
    private Integer sourceStatus;
    private LocalDateTime sourceUpdatedAt;
    private String payloadHash;
    private String bizHash;
    private String syncStatus;
    private String lastAction;
    private LocalDateTime lastActionTime;
    private Integer retryCount;
    private LocalDateTime nextRetryTime;
    private String lastError;
    private String rawPayload;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
