package com.erp.mapper;

import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.entity.PurchaseReturn;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** purchase_return Mapper。 */
@Mapper
public interface PurchaseReturnMapper {

    List<PurchaseReturn> selectPage(@Param("query") PurchaseBillQueryDTO query,
                                    @Param("offset") int offset,
                                    @Param("size") int size);

    long countPage(@Param("query") PurchaseBillQueryDTO query);

    PurchaseReturn selectById(@Param("id") Long id);

    PurchaseReturn selectByIdForUpdate(@Param("id") Long id);

    PurchaseReturn selectByClientRequestId(@Param("clientRequestId") String clientRequestId);

    /** 入库单下是否已有已审核退货单，用于入库反审核拦截 */
    int countAuditedByIn(@Param("inId") Long inId);

    int insert(PurchaseReturn purchaseReturn);

    int update(PurchaseReturn purchaseReturn);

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
