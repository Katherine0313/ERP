package com.erp.mapper;

import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.entity.PurchaseIn;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** purchase_in Mapper。 */
@Mapper
public interface PurchaseInMapper {

    List<PurchaseIn> selectPage(@Param("query") PurchaseBillQueryDTO query,
                                @Param("offset") int offset,
                                @Param("size") int size);

    long countPage(@Param("query") PurchaseBillQueryDTO query);

    PurchaseIn selectById(@Param("id") Long id);

    PurchaseIn selectByIdForUpdate(@Param("id") Long id);

    PurchaseIn selectByClientRequestId(@Param("clientRequestId") String clientRequestId);

    /** 订单下已审核入库单数量，用于订单反审核拦截 */
    int countAuditedByOrder(@Param("orderId") Long orderId);

    int insert(PurchaseIn purchaseIn);

    int update(PurchaseIn purchaseIn);

    int audit(@Param("id") Long id,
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
}
