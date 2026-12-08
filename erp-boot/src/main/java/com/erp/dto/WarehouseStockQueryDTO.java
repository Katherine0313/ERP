package com.erp.dto;

import lombok.Data;

/** 仓储库存结存分页查询。 */
@Data
public class WarehouseStockQueryDTO {

    /** 仓库 id，为空或 0 走默认仓 */
    private Long depotId;

    private Long categoryId;

    /** SKU 编码 / 条码 / 商品名关键字 */
    private String keyword;

    /** 仅看有库存（qty > 0） */
    private Boolean onlyStock;

    /** 仅看预警（低于下限或高于上限） */
    private Boolean onlyWarning;

    private Integer pageNum;

    private Integer pageSize;
}
