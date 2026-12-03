package com.erp.mapper;

import com.erp.entity.RetailOrderItem;
import com.erp.vo.RetailOrderItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** retail_order_item Mapper。 */
@Mapper
public interface RetailOrderItemMapper {

    List<RetailOrderItemVO> selectByOrderId(@Param("orderId") Long orderId);

    List<RetailOrderItemVO> selectByOrderIds(@Param("orderIds") List<Long> orderIds);

    List<RetailOrderItem> selectEntitiesByOrderId(@Param("orderId") Long orderId);

    int batchInsert(@Param("items") List<RetailOrderItem> items);

    int markDeletedByOrderId(@Param("orderId") Long orderId,
                             @Param("updatedBy") Long updatedBy,
                             @Param("updateTime") LocalDateTime updateTime);

    int updateCost(@Param("id") Long id,
                   @Param("costPrice") BigDecimal costPrice,
                   @Param("costAmount") BigDecimal costAmount,
                   @Param("updatedBy") Long updatedBy,
                   @Param("updateTime") LocalDateTime updateTime);
}
