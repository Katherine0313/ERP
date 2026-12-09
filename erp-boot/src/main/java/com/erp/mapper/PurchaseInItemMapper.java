package com.erp.mapper;

import com.erp.entity.PurchaseInItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/** purchase_in_item Mapper。 */
@Mapper
public interface PurchaseInItemMapper {

    List<PurchaseInItem> selectByInId(@Param("inId") Long inId);

    PurchaseInItem selectById(@Param("id") Long id);

    int batchInsert(@Param("items") List<PurchaseInItem> items);

    int physicalDeleteByInId(@Param("inId") Long inId);

    /** 审核后回填成本 */
    int updateCost(@Param("id") Long id,
                   @Param("costPrice") BigDecimal costPrice,
                   @Param("costAmount") BigDecimal costAmount);
}
