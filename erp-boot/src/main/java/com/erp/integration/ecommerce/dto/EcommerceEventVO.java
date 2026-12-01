package com.erp.integration.ecommerce.dto;

import lombok.Data;

import java.time.LocalDateTime;

/** 事件列表行，不含原始报文。 */
@Data
public class EcommerceEventVO {

    private Long id;
    private String eventId;
    private String eventType;
    private String sourceOrderNo;
    private Integer orderStatus;
    private String processStatus;
    private Integer retryCount;
    private String lastError;
    private LocalDateTime occurredAt;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
