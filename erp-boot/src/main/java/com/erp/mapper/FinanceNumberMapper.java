package com.erp.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
public interface FinanceNumberMapper {

    int increaseSequence(@Param("bizType") String bizType,
                         @Param("updateTime") LocalDateTime updateTime);

    Long selectSequence(@Param("bizType") String bizType);
}
