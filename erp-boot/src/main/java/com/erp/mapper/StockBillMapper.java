package com.erp.mapper;

import com.erp.dto.StockBillQueryDTO;
import com.erp.entity.StockBill;
import com.erp.vo.StockBillListVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** stock_bill Mapper。 */
@Mapper
public interface StockBillMapper {

    List<StockBillListVO> selectPage(@Param("query") StockBillQueryDTO query,
                                     @Param("offset") int offset,
                                     @Param("size") int size);

    long countPage(@Param("query") StockBillQueryDTO query);

    StockBill selectById(@Param("id") Long id);

    /** 锁定单据，用于审核/反审核/作废。 */
    StockBill selectByIdForUpdate(@Param("id") Long id);

    StockBill selectByClientRequestId(@Param("clientRequestId") String clientRequestId);

    int insert(StockBill bill);

    /** 仅草稿可改，且不允许改单号与类型。 */
    int update(StockBill bill);

    int audit(@Param("id") Long id,
              @Param("totalCostAmount") BigDecimal totalCostAmount,
              @Param("auditBy") Long auditBy,
              @Param("auditTime") LocalDateTime auditTime,
              @Param("updatedBy") Long updatedBy,
              @Param("updateTime") LocalDateTime updateTime);

    int unaudit(@Param("id") Long id,
                @Param("updatedBy") Long updatedBy,
                @Param("updateTime") LocalDateTime updateTime);

    int voidBill(@Param("id") Long id,
                 @Param("updatedBy") Long updatedBy,
                 @Param("updateTime") LocalDateTime updateTime);

    int softDelete(@Param("id") Long id,
                   @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy,
                   @Param("updateTime") LocalDateTime updateTime);

    int increaseSequence(@Param("bizType") String bizType,
                         @Param("updateTime") LocalDateTime updateTime);

    Long selectSequence(@Param("bizType") String bizType);
}
