package com.erp.mapper;

import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.entity.PurchaseOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** purchase_order Mapper。 */
@Mapper
public interface PurchaseOrderMapper {

    List<PurchaseOrder> selectPage(@Param("query") PurchaseBillQueryDTO query,
                                   @Param("offset") int offset,
                                   @Param("size") int size);

    long countPage(@Param("query") PurchaseBillQueryDTO query);

    PurchaseOrder selectById(@Param("id") Long id);

    PurchaseOrder selectByIdForUpdate(@Param("id") Long id);

    PurchaseOrder selectByClientRequestId(@Param("clientRequestId") String clientRequestId);

    /** 可入库订单下拉：已审核且未全部入库 */
    List<PurchaseOrder> selectOpen(@Param("supplierId") Long supplierId);

    int insert(PurchaseOrder order);

    int update(PurchaseOrder order);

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

    int updateExecuteStatus(@Param("id") Long id,
                            @Param("executeStatus") String executeStatus,
                            @Param("updatedBy") Long updatedBy,
                            @Param("updateTime") LocalDateTime updateTime);
}
