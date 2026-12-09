package com.erp.mapper;

import com.erp.entity.PurchaseRequisitionItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** purchase_requisition_item Mapper。明细不软删，编辑时物理删除后重建。 */
@Mapper
public interface PurchaseRequisitionItemMapper {

    List<PurchaseRequisitionItem> selectByRequisitionId(@Param("requisitionId") Long requisitionId);

    int batchInsert(@Param("items") List<PurchaseRequisitionItem> items);

    int physicalDeleteByRequisitionId(@Param("requisitionId") Long requisitionId);

    /** 转单后累加已转数量 */
    int increaseOrderedQty(@Param("id") Long id, @Param("qty") Long qty);
}
