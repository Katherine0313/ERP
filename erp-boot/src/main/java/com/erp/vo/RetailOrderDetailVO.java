package com.erp.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/** 零售单详情。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RetailOrderDetailVO extends RetailOrderListVO {

    private Long depotId;
    private Long auditBy;
    private String clientRequestId;
    private List<RetailOrderItemVO> items;
    /** 改价记录（只有发生过改价才非空） */
    private List<RetailPriceChangeLogVO> priceChangeLogs;
}
