package com.erp.integration.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class EcommerceSyncRecordVO {

    @Schema(description = "主键ID")
    private Long id;
    @Schema(description = "外部订单号")
    private String sourceOrderNo;
    @Schema(description = "外部订单ID")
    private String sourceOrderId;
    @Schema(description = "外部订单状态")
    private Integer sourceStatus;
    @Schema(description = "同步状态")
    private String syncStatus;
    @Schema(description = "ERP 订单ID")
    private Long erpOrderId;
    @Schema(description = "重试次数")
    private Integer retryCount;
    @Schema(description = "下次重试时间")
    private LocalDateTime nextRetryTime;
    @Schema(description = "最近一次错误信息")
    private String lastError;
    @Schema(description = "最近一次操作")
    private String lastAction;
    @Schema(description = "最近一次操作时间")
    private LocalDateTime lastActionTime;
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
    @Schema(description = "原始报文（JSON）")
    private String rawPayload;
}
