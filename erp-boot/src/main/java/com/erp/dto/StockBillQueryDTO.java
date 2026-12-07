package com.erp.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** 库存单据分页查询条件，billType 必传。 */
@Data
public class StockBillQueryDTO {

    /** 单号或对方名称模糊匹配 */
    private String keyword;

    /** PURCHASE_IN / OTHER_IN / OTHER_OUT */
    private String billType;

    /** 0草稿 1已审核 2已作废 */
    private String status;

    private Long depotId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate bizDateStart;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate bizDateEnd;

    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
