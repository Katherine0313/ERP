package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.dto.PurchaseReturnSaveDTO;
import com.erp.entity.PurchaseReturn;

/** 采购退货服务。 */
public interface PurchaseReturnService {

    PageResult<PurchaseReturn> page(PurchaseBillQueryDTO query);

    PurchaseReturn detail(Long id);

    Long create(PurchaseReturnSaveDTO dto);

    void update(Long id, PurchaseReturnSaveDTO dto);

    void delete(Long id);

    /** 审核：按原入库成本出库，写库存与流水 */
    void audit(Long id);

    void unaudit(Long id);

    void voidBill(Long id);
}
