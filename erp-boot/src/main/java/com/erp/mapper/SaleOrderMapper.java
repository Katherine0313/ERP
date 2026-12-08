package com.erp.mapper;

import com.erp.dto.SaleOrderQueryDTO;
import com.erp.entity.SaleOrder;
import com.erp.vo.SaleOrderListVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** sales_order Mapper。 */
@Mapper
public interface SaleOrderMapper {

    List<SaleOrderListVO> selectPage(@Param("query") SaleOrderQueryDTO query,
                                     @Param("offset") int offset,
                                     @Param("size") int size);

    long countPage(@Param("query") SaleOrderQueryDTO query);

    SaleOrder selectById(@Param("id") Long id);

    /** 锁定源订单行，用于退货数量校验与审核，防止并发超退。 */
    SaleOrder selectByIdForUpdate(@Param("id") Long id);

    int insert(SaleOrder order);

    int update(SaleOrder order);

    int updateStatus(@Param("id") Long id,
                     @Param("fromStatus") String fromStatus,
                     @Param("toStatus") String toStatus,
                     @Param("updatedBy") Long updatedBy,
                     @Param("updateTime") LocalDateTime updateTime);

    int updateOutStatus(@Param("id") Long id, @Param("outStatus") String outStatus);

    int softDelete(@Param("id") Long id,
                   @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy,
                   @Param("updateTime") LocalDateTime updateTime);

    int increaseSequence(@Param("bizType") String bizType,
                         @Param("updateTime") LocalDateTime updateTime);

    Long selectSequence(@Param("bizType") String bizType);
}
