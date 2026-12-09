package com.erp.mapper;

import com.erp.dto.FinanceInoutItemQueryDTO;
import com.erp.entity.FinanceInoutItem;
import com.erp.vo.FinanceInoutItemListVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** finance_inout_item Mapper。 */
@Mapper
public interface FinanceInoutItemMapper {

    List<FinanceInoutItemListVO> selectPage(@Param("query") FinanceInoutItemQueryDTO query,
                                            @Param("offset") int offset,
                                            @Param("size") int size);

    long countPage(@Param("query") FinanceInoutItemQueryDTO query);

    List<FinanceInoutItemListVO> listOptions(@Param("direction") String direction,
                                             @Param("status") String status);

    FinanceInoutItem selectById(@Param("id") Long id);

    int countByNameAndDirection(@Param("itemName") String itemName,
                                @Param("direction") String direction,
                                @Param("excludeId") Long excludeId);

    int insert(FinanceInoutItem item);

    int update(FinanceInoutItem item);

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("updatedBy") Long updatedBy,
                     @Param("updateTime") LocalDateTime updateTime);

    int softDelete(@Param("id") Long id,
                   @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy,
                   @Param("updateTime") LocalDateTime updateTime);

    int countBill(@Param("id") Long id);
}
