package com.erp.mapper;

import com.erp.entity.PurchaseOrderItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** purchase_order_item Mapper。 */
@Mapper
public interface PurchaseOrderItemMapper {

    List<PurchaseOrderItem> selectByOrderId(@Param("orderId") Long orderId);

    int batchInsert(@Param("items") List<PurchaseOrderItem> items);

    int physicalDeleteByOrderId(@Param("orderId") Long orderId);

    /** 入库审核回写，超过订单数量时影响行数为 0 */
    int increaseReceiveQty(@Param("id") Long id, @Param("qty") Long qty);

    /** 入库反审核回退，已入库数量不足时影响行数为 0 */
    int decreaseReceiveQty(@Param("id") Long id, @Param("qty") Long qty);

    Long sumBaseQtyByOrder(@Param("orderId") Long orderId);

    Long sumReceiveQtyByOrder(@Param("orderId") Long orderId);
}
