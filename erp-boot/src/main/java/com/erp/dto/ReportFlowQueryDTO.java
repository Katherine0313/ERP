package com.erp.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** 报表明细分页查询条件。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ReportFlowQueryDTO extends ReportQueryDTO {

    /** IN 入库 / OUT 出库，明细与汇总接口必传 */
    private String direction;

    /** 库存流水业务类型，见 WAREHOUSE_STOCK_BIZ_TYPE */
    private String bizType;
}
