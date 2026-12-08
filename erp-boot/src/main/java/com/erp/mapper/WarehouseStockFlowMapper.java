package com.erp.mapper;

import com.erp.dto.WarehouseStockFlowQueryDTO;
import com.erp.vo.WarehouseStockFlowVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 仓储库存流水查询。 */
@Mapper
public interface WarehouseStockFlowMapper {

    List<WarehouseStockFlowVO> selectFlowPage(@Param("query") WarehouseStockFlowQueryDTO query,
                                              @Param("offset") int offset,
                                              @Param("size") int size);

    long countFlowPage(@Param("query") WarehouseStockFlowQueryDTO query);
}
