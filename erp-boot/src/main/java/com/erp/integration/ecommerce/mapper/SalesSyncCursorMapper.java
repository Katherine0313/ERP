package com.erp.integration.ecommerce.mapper;

import com.erp.integration.ecommerce.entity.SalesSyncCursor;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
public interface SalesSyncCursorMapper {

    int insertIgnore(@Param("sourceSystem") String sourceSystem,
                     @Param("cursorUpdatedAt") LocalDateTime cursorUpdatedAt);

    SalesSyncCursor selectBySourceSystem(@Param("sourceSystem") String sourceSystem);

    int upsert(@Param("sourceSystem") String sourceSystem,
               @Param("cursorUpdatedAt") LocalDateTime cursorUpdatedAt,
               @Param("cursorId") Long cursorId,
               @Param("updateTime") LocalDateTime updateTime);
}
