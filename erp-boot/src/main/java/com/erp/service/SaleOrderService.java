package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.SaleOrderQueryDTO;
import com.erp.dto.SaleOrderSaveDTO;
import com.erp.vo.SaleOrderDetailVO;
import com.erp.vo.SaleOrderListVO;
import com.erp.vo.SalePriceVO;

/** 销售订单服务。 */
public interface SaleOrderService {

    PageResult<SaleOrderListVO> page(SaleOrderQueryDTO query);

    SaleOrderDetailVO detail(Long id);

    Long create(SaleOrderSaveDTO dto);

    void update(Long id, SaleOrderSaveDTO dto);

    void delete(Long id);

    void audit(Long id);

    void unaudit(Long id);

    void voidBill(Long id);

    SalePriceVO price(Long customerId, Long skuId, Long unitId);
}
