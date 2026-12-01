package com.erp.integration.ecommerce.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 电商 MQ 事件接收记录，对应 sales_external_event。 */
@Data
public class SalesExternalEvent {

    private Long id;
    private String sourceSystem;
    private String eventId;
    /** ORDER_PAID / ORDER_CANCELLED / ORDER_REFUNDED */
    private String eventType;
    private String sourceOrderNo;
    private Integer orderStatus;
    /** RECEIVED / PROCESSED / IGNORED / MANUAL / FAILED */
    private String processStatus;
    private Integer retryCount;
    private String lastError;
    private String rawPayload;
    private LocalDateTime occurredAt;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
