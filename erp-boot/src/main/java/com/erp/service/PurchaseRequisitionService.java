package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.dto.PurchaseRequisitionSaveDTO;
import com.erp.dto.RequisitionToOrderDTO;
import com.erp.entity.PurchaseRequisition;

/** 请购单服务。 */
public interface PurchaseRequisitionService {

    PageResult<PurchaseRequisition> page(PurchaseBillQueryDTO query);

    PurchaseRequisition detail(Long id);

    Long create(PurchaseRequisitionSaveDTO dto);

    void update(Long id, PurchaseRequisitionSaveDTO dto);

    void delete(Long id);

    void audit(Long id);

    void unaudit(Long id);

    void voidBill(Long id);

    /** 转采购订单草稿，返回采购订单 id */
    Long toOrder(Long id, RequisitionToOrderDTO dto);
}
