package com.erp.mapper;

import com.erp.dto.RetailStockFlowQueryDTO;
import com.erp.entity.RetailStockFlow;
import com.erp.vo.RetailStockFlowVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** retail_stock_flow Mapper。 */
@Mapper
public interface RetailStockFlowMapper {

    int batchInsert(@Param("flows") List<RetailStockFlow> flows);

    /** 统计某门店某业务类型的流水条数（期初只允许执行一次）。 */
    int countByBizType(@Param("depotId") Long depotId,
                       @Param("bizType") String bizType);

    List<RetailStockFlowVO> selectFlowPage(@Param("query") RetailStockFlowQueryDTO query,
                                           @Param("offset") int offset,
                                           @Param("size") int size);

    long countFlowPage(@Param("query") RetailStockFlowQueryDTO query);
}
