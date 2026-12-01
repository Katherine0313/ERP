package com.erp.integration.ecommerce.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/** 电商订单事件体：只带订单号，全量报文由消费者回调集成接口获取。 */
@Data
public class EcommerceOrderEvent {

    private String eventId;
    /** ORDER_PAID / ORDER_CANCELLED / ORDER_REFUNDED */
    private String eventType;
    private String sourceSystem;
    private String orderNo;
    private Integer orderStatus;
    private Integer version;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime occurredAt;
}
