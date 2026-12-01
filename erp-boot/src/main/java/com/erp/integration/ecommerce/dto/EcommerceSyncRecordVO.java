package com.erp.integration.ecommerce.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class EcommerceSyncRecordVO {

    private Long id;
    private String sourceOrderNo;
    private String sourceOrderId;
    private Integer sourceStatus;
    private String syncStatus;
    private Long erpOrderId;
    private Integer retryCount;
    private LocalDateTime nextRetryTime;
    private String lastError;
    private String lastAction;
    private LocalDateTime lastActionTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String rawPayload;
}
