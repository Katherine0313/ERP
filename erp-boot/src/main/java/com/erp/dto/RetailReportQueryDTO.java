package com.erp.dto;

import lombok.Data;

import java.time.LocalDateTime;

/** 零售统计查询条件。 */
@Data
public class RetailReportQueryDTO {

    private LocalDateTime bizDateStart;
    private LocalDateTime bizDateEnd;
    private Long salerId;
    /** 只统计特定收款方式（零售额侧） */
    private String payMethod;
    /** 只统计特定退款方式（退货额侧） */
    private String refundMethod;
}
