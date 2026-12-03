package com.erp.integration.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/** 事件列表行，不含原始报文。 */
@Data
public class EcommerceEventVO {

    @Schema(description = "主键ID")
    private Long id;
    @Schema(description = "事件ID（外部唯一标识）")
    private String eventId;
    @Schema(description = "事件类型：ORDER_PAID/ORDER_CANCELLED/ORDER_REFUNDED")
    private String eventType;
    @Schema(description = "外部订单号")
    private String sourceOrderNo;
    @Schema(description = "外部订单状态")
    private Integer orderStatus;
    @Schema(description = "处理状态：RECEIVED/PROCESSED/IGNORED/MANUAL/FAILED")
    private String processStatus;
    @Schema(description = "重试次数")
    private Integer retryCount;
    @Schema(description = "最近一次错误信息")
    private String lastError;
    @Schema(description = "事件发生时间")
    private LocalDateTime occurredAt;
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
