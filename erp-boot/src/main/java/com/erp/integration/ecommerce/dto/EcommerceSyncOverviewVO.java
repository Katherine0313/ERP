package com.erp.integration.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Data
public class EcommerceSyncOverviewVO {

    @Schema(description = "同步记录总数")
    private long total;
    @Schema(description = "各同步状态数量")
    private Map<String, Long> statusCounts = new LinkedHashMap<>();
    @Schema(description = "增量游标最后更新时间")
    private LocalDateTime lastCursorUpdatedAt;
    @Schema(description = "增量游标最后事件ID")
    private Long lastCursorId;
    @Schema(description = "最近一次对账日期")
    private LocalDate lastReconcileDate;
    @Schema(description = "最近一次对账状态")
    private String lastReconcileStatus;
    @Schema(description = "最近一次对账不一致数量")
    private Integer lastReconcileMismatchCount;
}
