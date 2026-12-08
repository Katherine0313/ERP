package com.erp.mapper;

import com.erp.dto.WarehouseStockQueryDTO;
import com.erp.vo.WarehouseStockSummaryVO;
import com.erp.vo.WarehouseStockVO;
import com.erp.vo.WarehouseWarningVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/** 仓储库存结存、汇总、预警与上下限读写。 */
@Mapper
public interface WarehouseStockMapper {

    List<WarehouseStockVO> selectPage(@Param("query") WarehouseStockQueryDTO query,
                                      @Param("offset") int offset,
                                      @Param("size") int size);

    long countPage(@Param("query") WarehouseStockQueryDTO query);

    List<WarehouseStockSummaryVO> selectSummary();

    List<WarehouseWarningVO> selectWarning(@Param("depotId") Long depotId);

    /** 盘点快照：按仓库取当前有库存的 SKU。 */
    List<WarehouseStockVO> selectSnapshot(@Param("depotId") Long depotId);

    int upsertPolicy(@Param("depotId") Long depotId,
                     @Param("skuId") Long skuId,
                     @Param("lowQty") BigDecimal lowQty,
                     @Param("highQty") BigDecimal highQty);
}
