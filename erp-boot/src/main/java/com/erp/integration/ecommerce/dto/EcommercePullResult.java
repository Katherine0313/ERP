package com.erp.integration.ecommerce.dto;

import lombok.Data;

@Data
public class EcommercePullResult {

    private long processedCount;
    private long successCount;
    private long failureCount;
    private long ignoredCount;
    private boolean skipped;
    private String message;

    public static EcommercePullResult skipped() {
        EcommercePullResult result = new EcommercePullResult();
        result.setSkipped(true);
        result.setMessage("已有电商订单拉取任务正在运行");
        return result;
    }
}
