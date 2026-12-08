package com.erp.service;

import java.time.LocalDateTime;

/** 财务单号序列服务。 */
public interface FinanceNumberService {

    String next(String bizType, String prefix, LocalDateTime now);
}
