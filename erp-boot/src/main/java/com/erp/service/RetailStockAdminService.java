package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.RetailStockAdjustDTO;
import com.erp.dto.RetailStockFlowQueryDTO;
import com.erp.vo.RetailStockFlowVO;
import com.erp.vo.RetailStockListResultVO;

/** 零售库存期初 / 调整。 */
public interface RetailStockAdminService {

    /** 库存列表（分页） + 期初是否已执行。 */
    RetailStockListResultVO list(Long depotId, String skuKeyword, Integer pageNum, Integer pageSize);

    /** 库存流水分页。 */
    PageResult<RetailStockFlowVO> flowPage(RetailStockFlowQueryDTO query);

    /** 期初 OPENING 或调整 ADJUST；自动回写 retail_stock_flow。 */
    void adjust(RetailStockAdjustDTO dto);
}
