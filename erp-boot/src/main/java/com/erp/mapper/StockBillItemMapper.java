package com.erp.mapper;

import com.erp.entity.StockBillItem;
import com.erp.vo.StockBillItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/** stock_bill_item Mapper。明细不软删，编辑时物理删除后重建。 */
@Mapper
public interface StockBillItemMapper {

    List<StockBillItemVO> selectByBillId(@Param("billId") Long billId);

    List<StockBillItem> selectEntitiesByBillId(@Param("billId") Long billId);

    int batchInsert(@Param("items") List<StockBillItem> items);

    int physicalDeleteByBillId(@Param("billId") Long billId);

    int updateCost(@Param("id") Long id,
                   @Param("costPrice") BigDecimal costPrice,
                   @Param("costAmount") BigDecimal costAmount);
}
