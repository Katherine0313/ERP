package com.erp.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/** 采购单号序列，复用 sales_bill_sequence。 */
@Mapper
public interface PurchaseNumberMapper {

    void increaseSequence(@Param("bizType") String bizType,
                          @Param("updateTime") LocalDateTime updateTime);

    Long selectSequence(@Param("bizType") String bizType);
}
