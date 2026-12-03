package com.erp.mapper;

import com.erp.entity.RetailOperationLog;
import com.erp.vo.RetailPriceChangeLogVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** retail_operation_log Mapper。 */
@Mapper
public interface RetailOperationLogMapper {

    int batchInsert(@Param("logs") List<RetailOperationLog> logs);

    int deleteByOrderId(@Param("orderId") Long orderId);

    List<RetailPriceChangeLogVO> selectPriceChanges(@Param("orderId") Long orderId);
}
