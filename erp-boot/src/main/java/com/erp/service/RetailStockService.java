package com.erp.service;

import com.erp.entity.RetailOrder;
import com.erp.entity.RetailOrderItem;
import com.erp.entity.RetailReturn;
import com.erp.entity.RetailReturnItem;
import com.erp.vo.RetailStockVO;

import java.time.LocalDateTime;
import java.util.List;

/** 零售库存服务。 */
public interface RetailStockService {

    /** 审核扣减库存并写 RETAIL_SALE/OUT 流水，同时回写明细成本。 */
    void deduct(RetailOrder order, List<RetailOrderItem> items, LocalDateTime now);

    /** 反审核回补库存并写 RETAIL_SALE_REVERSE/IN 流水。 */
    void restore(RetailOrder order, List<RetailOrderItem> items, LocalDateTime now);

    /** 退货审核回补库存：按当前移动加权均价入库，写 RETAIL_RETURN/IN 流水，回写退货明细成本与实退分摊。 */
    void returnIn(RetailReturn returns, List<RetailReturnItem> items, LocalDateTime now);

    /** 退货反审核扣回库存：条件更新防负库存，写 RETAIL_RETURN_REVERSE/OUT 流水。 */
    void returnReverse(RetailReturn returns, List<RetailReturnItem> items, LocalDateTime now);

    RetailStockVO getStock(Long depotId, Long skuId);

    /** 确保该 SKU 在该仓库有库存行（无原单退货入库前补空行）。 */
    void ensureStockRow(Long depotId, Long skuId, LocalDateTime now);
}
