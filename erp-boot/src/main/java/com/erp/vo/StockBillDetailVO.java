package com.erp.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/** 库存单据详情。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class StockBillDetailVO extends StockBillListVO {

    private Long toDepotId;
    private Long auditBy;
    private String sourceType;
    private Long sourceId;
    private String sourceNo;
    private String clientRequestId;
    private List<StockBillItemVO> items;
}
