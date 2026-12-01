package com.erp.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** 销售退货分页查询条件。 */
@Data
public class SaleReturnQueryDTO {

    /** 退货单号 / 源订单号 / 客户名称模糊匹配 */
    private String keyword;

    private Long customerId;
    private String status;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate bizDateStart;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate bizDateEnd;

    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
