package com.erp.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** 零售单分页查询条件。 */
@Data
public class RetailOrderQueryDTO {

    /** 单号模糊匹配 */
    private String keyword;

    private String status;
    private String payMethod;
    private Long salerId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate bizDateStart;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate bizDateEnd;

    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
