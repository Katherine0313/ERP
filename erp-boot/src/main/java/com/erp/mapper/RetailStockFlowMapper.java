package com.erp.mapper;

import com.erp.dto.RetailStockFlowQueryDTO;
import com.erp.vo.RetailStockFlowVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** stock_flow 查询 Mapper；写入见 StockFlowMapper。 */
@Mapper
public interface RetailStockFlowMapper {

    /** 统计某门店某业务类型的流水条数（期初只允许执行一次）。 */
    int countByBizType(@Param("depotId") Long depotId,
                       @Param("bizType") String bizType);

    List<RetailStockFlowVO> selectFlowPage(@Param("query") RetailStockFlowQueryDTO query,
                                           @Param("offset") int offset,
                                           @Param("size") int size);

    long countFlowPage(@Param("query") RetailStockFlowQueryDTO query);
}
