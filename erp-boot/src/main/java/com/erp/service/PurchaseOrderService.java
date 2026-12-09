package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.dto.PurchaseOrderSaveDTO;
import com.erp.dto.RequisitionToOrderDTO;
import com.erp.entity.PurchaseOrder;
import com.erp.entity.PurchaseOrderItem;
import com.erp.entity.PurchaseRequisition;
import com.erp.entity.PurchaseRequisitionItem;
import com.erp.vo.PurchasePriceVO;

import java.util.List;

/** 采购订单服务。 */
public interface PurchaseOrderService {

    PageResult<PurchaseOrder> page(PurchaseBillQueryDTO query);

    PurchaseOrder detail(Long id);

    Long create(PurchaseOrderSaveDTO dto);

    void update(Long id, PurchaseOrderSaveDTO dto);

    void delete(Long id);

    void audit(Long id);

    void unaudit(Long id);

    void voidBill(Long id);

    /** 可入库订单下拉：已审核且未全部入库 */
    List<PurchaseOrder> open(Long supplierId);

    /** 订单可入库明细，remainingQty 为剩余数量 */
    List<PurchaseOrderItem> availableItems(Long orderId);

    /** 请购单转采购订单，返回新订单 id */
    Long createFromRequisition(PurchaseRequisition requisition,
                               List<PurchaseRequisitionItem> items,
                               RequisitionToOrderDTO dto);

    /** 采购取价：供应商价 > 通用采购价 > 商品成本价 */
    PurchasePriceVO price(Long supplierId, Long skuId, Long unitId);
}
