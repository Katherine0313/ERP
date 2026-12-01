package com.erp.integration.ecommerce.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Data
public class EcommerceSyncOverviewVO {

    private long total;
    private Map<String, Long> statusCounts = new LinkedHashMap<>();
    private LocalDateTime lastCursorUpdatedAt;
    private Long lastCursorId;
    private LocalDate lastReconcileDate;
    private String lastReconcileStatus;
    private Integer lastReconcileMismatchCount;
}
