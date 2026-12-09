package com.erp.mapper;

import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.entity.PurchaseRequisition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** purchase_requisition Mapper。 */
@Mapper
public interface PurchaseRequisitionMapper {

    List<PurchaseRequisition> selectPage(@Param("query") PurchaseBillQueryDTO query,
                                          @Param("offset") int offset,
                                          @Param("size") int size);

    long countPage(@Param("query") PurchaseBillQueryDTO query);

    PurchaseRequisition selectById(@Param("id") Long id);

    PurchaseRequisition selectByIdForUpdate(@Param("id") Long id);

    PurchaseRequisition selectByClientRequestId(@Param("clientRequestId") String clientRequestId);

    int insert(PurchaseRequisition requisition);

    int update(PurchaseRequisition requisition);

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

    int updateTransferStatus(@Param("id") Long id,
                             @Param("transferStatus") String transferStatus,
                             @Param("updatedBy") Long updatedBy,
                             @Param("updateTime") LocalDateTime updateTime);
}
