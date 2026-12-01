package com.erp.integration.ecommerce.mapper;

import com.erp.integration.ecommerce.entity.SalesSyncReconcile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface SalesSyncReconcileMapper {

    int upsert(SalesSyncReconcile record);

    SalesSyncReconcile selectById(@Param("id") Long id);

    SalesSyncReconcile selectByDate(@Param("sourceSystem") String sourceSystem,
                                    @Param("businessDate") LocalDate businessDate);

    SalesSyncReconcile selectLatest(@Param("sourceSystem") String sourceSystem);

    List<SalesSyncReconcile> selectPage(@Param("sourceSystem") String sourceSystem,
                                        @Param("offset") int offset,
                                        @Param("size") int size);

    long countPage(@Param("sourceSystem") String sourceSystem);
}
