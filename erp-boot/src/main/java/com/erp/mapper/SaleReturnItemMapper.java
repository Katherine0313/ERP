package com.erp.mapper;

import com.erp.entity.SaleReturnItem;
import com.erp.vo.SaleReturnItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** sales_return_item Mapper。 */
@Mapper
public interface SaleReturnItemMapper {

    List<SaleReturnItemVO> selectByReturnId(@Param("returnId") Long returnId);

    int batchInsert(@Param("items") List<SaleReturnItem> items);

    int deleteByReturnId(@Param("returnId") Long returnId);

    int markDeletedByReturnId(@Param("returnId") Long returnId,
                              @Param("updatedBy") Long updatedBy,
                              @Param("updateTime") LocalDateTime updateTime);
}
