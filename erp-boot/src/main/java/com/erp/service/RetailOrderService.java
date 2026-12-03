package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.RetailOrderQueryDTO;
import com.erp.dto.RetailOrderSaveDTO;
import com.erp.vo.RetailOrderDetailVO;
import com.erp.vo.RetailOrderListVO;
import com.erp.vo.RetailSkuOptionVO;
import com.erp.vo.RetailStockVO;

import java.util.List;

/** 零售单服务。 */
public interface RetailOrderService {

    PageResult<RetailOrderListVO> page(RetailOrderQueryDTO query);

    RetailOrderDetailVO detail(Long id);

    Long create(RetailOrderSaveDTO dto);

    void update(Long id, RetailOrderSaveDTO dto);

    void delete(Long id);

    void audit(Long id);

    void unaudit(Long id);

    void voidBill(Long id);

    List<RetailSkuOptionVO> searchSkuOptions(String keyword);

    RetailStockVO getStock(Long skuId, Long depotId);
}
