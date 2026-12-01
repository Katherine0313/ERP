package com.erp.integration.ecommerce.mapper;

import com.erp.integration.ecommerce.dto.EcommerceSyncStatusCount;
import com.erp.integration.ecommerce.entity.SalesExternalOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface SalesExternalOrderMapper {

    int upsertSnapshot(SalesExternalOrder externalOrder);

    int updateSnapshot(SalesExternalOrder externalOrder);

    int upsertFailure(SalesExternalOrder externalOrder);

    SalesExternalOrder selectById(@Param("id") Long id);

    SalesExternalOrder selectBySourceOrderNoForUpdate(@Param("sourceSystem") String sourceSystem,
                                                       @Param("sourceOrderNo") String sourceOrderNo);

    List<SalesExternalOrder> selectPage(@Param("sourceSystem") String sourceSystem,
                                        @Param("syncStatus") String syncStatus,
                                        @Param("sourceOrderNo") String sourceOrderNo,
                                        @Param("startTime") LocalDateTime startTime,
                                        @Param("endTime") LocalDateTime endTime,
                                        @Param("offset") int offset,
                                        @Param("size") int size);

    long countPage(@Param("sourceSystem") String sourceSystem,
                   @Param("syncStatus") String syncStatus,
                   @Param("sourceOrderNo") String sourceOrderNo,
                   @Param("startTime") LocalDateTime startTime,
                   @Param("endTime") LocalDateTime endTime);

    List<EcommerceSyncStatusCount> countByStatus(@Param("sourceSystem") String sourceSystem);

    List<SalesExternalOrder> selectBySourceOrderNos(@Param("sourceSystem") String sourceSystem,
                                                     @Param("orderNos") List<String> orderNos);

    List<SalesExternalOrder> selectCreatedBetween(@Param("sourceSystem") String sourceSystem,
                                                   @Param("startTime") LocalDateTime startTime,
                                                   @Param("endTime") LocalDateTime endTime);

    int updateStatus(@Param("id") Long id,
                     @Param("syncStatus") String syncStatus,
                     @Param("lastError") String lastError,
                     @Param("updateTime") LocalDateTime updateTime);

    int updateLastAction(@Param("id") Long id,
                         @Param("syncStatus") String syncStatus,
                         @Param("lastAction") String lastAction,
                         @Param("lastError") String lastError,
                         @Param("updateTime") LocalDateTime updateTime);

    int markSuccess(@Param("id") Long id,
                    @Param("erpOrderId") Long erpOrderId,
                    @Param("updateTime") LocalDateTime updateTime);

    List<SalesExternalOrder> selectDueRetries(@Param("sourceSystem") String sourceSystem,
                                              @Param("now") LocalDateTime now,
                                              @Param("limit") int limit);
}
