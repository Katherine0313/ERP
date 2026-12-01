package com.erp.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** 销售订单分页查询条件。 */
@Data
public class SaleOrderQueryDTO {

    /** 订单号 / 客户名称模糊匹配 */
    private String keyword;

    private Long customerId;
    private Long salerId;
    private String status;
    private String executeStatus;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate bizDateStart;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate bizDateEnd;

    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
