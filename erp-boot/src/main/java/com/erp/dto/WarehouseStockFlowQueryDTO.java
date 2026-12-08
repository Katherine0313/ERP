package com.erp.dto;

import lombok.Data;

import java.time.LocalDateTime;

/** 仓储库存流水分页查询。 */
@Data
public class WarehouseStockFlowQueryDTO {

    /** 仓库 id，为空或 0 走默认仓 */
    private Long depotId;

    private Long skuId;

    private String bizType;

    /** SKU 编码 / 商品名关键字 */
    private String keyword;

    private LocalDateTime bizDateStart;

    private LocalDateTime bizDateEnd;

    private Integer pageNum;

    private Integer pageSize;
}
