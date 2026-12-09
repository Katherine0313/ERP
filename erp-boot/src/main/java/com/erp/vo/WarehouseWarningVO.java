package com.erp.vo;

import lombok.Data;

/** 库存预警行。 */
@Data
public class WarehouseWarningVO {

    private Long depotId;
    private String depotName;
    private Long skuId;
    private String skuCode;
    private String productName;
    private Long qty;
    private Long lowQty;
    private Long highQty;
    /** LOW 低库存 / HIGH 高库存 / NORMAL 库存正常 */
    private String level;
}
