package com.erp.dto;

import lombok.Data;

import java.time.LocalDateTime;

/** 零售库存流水分页查询入参。 */
@Data
public class RetailStockFlowQueryDTO {

    private Long depotId;
    private Long skuId;
    /** RETAIL_SALE/RETAIL_RETURN/RETAIL_RETURN_REVERSE/OPENING/ADJUST */
    private String bizType;
    private LocalDateTime bizDateStart;
    private LocalDateTime bizDateEnd;

    private Integer pageNum;
    private Integer pageSize;
}
