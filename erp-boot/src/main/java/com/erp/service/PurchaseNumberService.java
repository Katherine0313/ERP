package com.erp.service;

import java.time.LocalDateTime;

/** 采购单号生成，复用 sales_bill_sequence。 */
public interface PurchaseNumberService {

    /**
     * 生成单号：prefix + yyyyMMdd + 6位序列。
     *
     * @param bizType 业务类型，内部按「bizType_yyyyMMdd」隔离序列
     * @param prefix  单号前缀，如 QGD / CGDD / CGRK / CGTH
     */
    String next(String bizType, String prefix, LocalDateTime now);
}
