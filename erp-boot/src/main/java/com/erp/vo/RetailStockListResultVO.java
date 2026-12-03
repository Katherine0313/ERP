package com.erp.vo;

import lombok.Data;

import java.util.List;

/** 零售库存列表返回体：库存行 + 期初是否已执行。 */
@Data
public class RetailStockListResultVO {

    /** 该门店是否已执行过期初录入 */
    private Boolean openingDone;

    /** 符合筛选条件的总条数 */
    private Long total;

    private List<RetailStockListVO> rows;

    public static RetailStockListResultVO of(Boolean openingDone, Long total, List<RetailStockListVO> rows) {
        RetailStockListResultVO result = new RetailStockListResultVO();
        result.setOpeningDone(openingDone);
        result.setTotal(total);
        result.setRows(rows);
        return result;
    }
}
