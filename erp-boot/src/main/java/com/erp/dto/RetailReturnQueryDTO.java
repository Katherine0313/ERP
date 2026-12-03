package com.erp.dto;

import lombok.Data;

import java.time.LocalDateTime;

/** 零售退货单分页查询入参。 */
@Data
public class RetailReturnQueryDTO {

    /** 退货单号或原单号模糊匹配 */
    private String keyword;

    private String status;
    private String refundMethod;
    private Long salerId;
    private LocalDateTime bizDateStart;
    private LocalDateTime bizDateEnd;

    private Integer pageNum;
    private Integer pageSize;
}
