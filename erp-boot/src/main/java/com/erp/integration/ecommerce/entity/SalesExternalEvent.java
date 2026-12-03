package com.erp.integration.ecommerce.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/** 电商 MQ 事件接收记录，对应 sales_external_event。 */
@Data
public class SalesExternalEvent {

    @Schema(description = "主键ID")
    private Long id;
    @Schema(description = "来源系统")
    private String sourceSystem;
    @Schema(description = "事件ID（外部唯一标识）")
    private String eventId;
    /** ORDER_PAID / ORDER_CANCELLED / ORDER_REFUNDED */
    @Schema(description = "事件类型：ORDER_PAID/ORDER_CANCELLED/ORDER_REFUNDED")
    private String eventType;
    @Schema(description = "外部订单号")
    private String sourceOrderNo;
    @Schema(description = "外部订单状态")
    private Integer orderStatus;
    /** RECEIVED / PROCESSED / IGNORED / MANUAL / FAILED */
    @Schema(description = "处理状态：RECEIVED/PROCESSED/IGNORED/MANUAL/FAILED")
    private String processStatus;
    @Schema(description = "重试次数")
    private Integer retryCount;
    @Schema(description = "最近一次错误信息")
    private String lastError;
    @Schema(description = "原始报文（JSON）")
    private String rawPayload;
    @Schema(description = "事件发生时间")
    private LocalDateTime occurredAt;
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
