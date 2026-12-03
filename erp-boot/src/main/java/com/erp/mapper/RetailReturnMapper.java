package com.erp.mapper;

import com.erp.dto.RetailReturnQueryDTO;
import com.erp.entity.RetailReturn;
import com.erp.vo.RetailReturnListVO;
import com.erp.vo.RetailReturnSourceQtyVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** retail_return Mapper。 */
@Mapper
public interface RetailReturnMapper {

    List<RetailReturnListVO> selectPage(@Param("query") RetailReturnQueryDTO query,
                                        @Param("offset") int offset,
                                        @Param("size") int size);

    long countPage(@Param("query") RetailReturnQueryDTO query);

    RetailReturn selectById(@Param("id") Long id);

    RetailReturn selectByIdForUpdate(@Param("id") Long id);

    RetailReturn selectByClientRequestId(@Param("clientRequestId") String clientRequestId);

    RetailReturn selectByOrderNo(@Param("orderNo") String orderNo);

    /** 按 source_item_id 聚合其它已审核退货的基本数量，可选排除 excludeReturnId。 */
    List<RetailReturnSourceQtyVO> selectAuditedQtyBySourceItemIds(
            @Param("sourceOrderId") Long sourceOrderId,
            @Param("sourceItemIds") List<Long> sourceItemIds,
            @Param("excludeReturnId") Long excludeReturnId);

    /** 原单已审核退货实退合计。 */
    BigDecimal selectAuditedRefundAmount(@Param("sourceOrderId") Long sourceOrderId,
                                         @Param("excludeReturnId") Long excludeReturnId);

    int insert(RetailReturn returns);

    int update(RetailReturn returns);

    int updateStatus(@Param("id") Long id,
                     @Param("fromStatus") String fromStatus,
                     @Param("toStatus") String toStatus,
                     @Param("refundTime") LocalDateTime refundTime,
                     @Param("auditBy") Long auditBy,
                     @Param("auditTime") LocalDateTime auditTime,
                     @Param("updatedBy") Long updatedBy,
                     @Param("updateTime") LocalDateTime updateTime);

    int softDelete(@Param("id") Long id,
                   @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy,
                   @Param("updateTime") LocalDateTime updateTime);

    int updateCostAmount(@Param("id") Long id,
                         @Param("costAmount") BigDecimal costAmount,
                         @Param("updatedBy") Long updatedBy,
                         @Param("updateTime") LocalDateTime updateTime);

    int increaseSequence(@Param("bizType") String bizType,
                         @Param("updateTime") LocalDateTime updateTime);

    Long selectSequence(@Param("bizType") String bizType);
}
