package com.erp.mapper;

import com.erp.entity.SaleOrderItem;
import com.erp.vo.SaleOrderItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** sales_order_item Mapper。 */
@Mapper
public interface SaleOrderItemMapper {

    List<SaleOrderItemVO> selectByOrderId(@Param("orderId") Long orderId);

    int batchInsert(@Param("items") List<SaleOrderItem> items);

    int deleteByOrderId(@Param("orderId") Long orderId);

    int markDeletedByOrderId(@Param("orderId") Long orderId,
                             @Param("updatedBy") Long updatedBy,
                             @Param("updateTime") LocalDateTime updateTime);
}
