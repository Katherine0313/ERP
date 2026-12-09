package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.dto.PurchaseInSaveDTO;
import com.erp.entity.PurchaseIn;
import com.erp.entity.PurchaseInItem;

import java.util.List;

/** 采购入库服务。 */
public interface PurchaseInService {

    PageResult<PurchaseIn> page(PurchaseBillQueryDTO query);

    PurchaseIn detail(Long id);

    Long create(PurchaseInSaveDTO dto);

    void update(Long id, PurchaseInSaveDTO dto);

    void delete(Long id);

    /** 审核：写库存与流水，回写采购订单入库进度 */
    void audit(Long id);

    void unaudit(Long id);

    void voidBill(Long id);

    /** 原入库单可退明细，remainingQty 为剩余可退数量 */
    List<PurchaseInItem> availableItems(Long inId);
}
