package com.erp.mapper;

import com.erp.entity.PurchaseReturnItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/** purchase_return_item Mapper。 */
@Mapper
public interface PurchaseReturnItemMapper {

    List<PurchaseReturnItem> selectByReturnId(@Param("returnId") Long returnId);

    int batchInsert(@Param("items") List<PurchaseReturnItem> items);

    int physicalDeleteByReturnId(@Param("returnId") Long returnId);

    int updateCost(@Param("id") Long id,
                   @Param("costPrice") BigDecimal costPrice,
                   @Param("costAmount") BigDecimal costAmount);

    /** 原入库明细已审核退货数量（基本单位） */
    Long selectReturnedQtyByInItem(@Param("inItemId") Long inItemId);
}
