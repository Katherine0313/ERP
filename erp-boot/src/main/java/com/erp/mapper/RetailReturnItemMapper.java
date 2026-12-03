package com.erp.mapper;

import com.erp.entity.RetailReturnItem;
import com.erp.vo.RetailReturnItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** retail_return_item Mapper。 */
@Mapper
public interface RetailReturnItemMapper {

    List<RetailReturnItemVO> selectByReturnId(@Param("returnId") Long returnId);

    List<RetailReturnItemVO> selectByReturnIds(@Param("returnIds") List<Long> returnIds);

    List<RetailReturnItem> selectEntitiesByReturnId(@Param("returnId") Long returnId);

    int batchInsert(@Param("items") List<RetailReturnItem> items);

    int markDeletedByReturnId(@Param("returnId") Long returnId,
                              @Param("updatedBy") Long updatedBy,
                              @Param("updateTime") LocalDateTime updateTime);

    int updateCost(@Param("id") Long id,
                   @Param("costPrice") BigDecimal costPrice,
                   @Param("costAmount") BigDecimal costAmount,
                   @Param("refundAmount") BigDecimal refundAmount,
                   @Param("updatedBy") Long updatedBy,
                   @Param("updateTime") LocalDateTime updateTime);
}
