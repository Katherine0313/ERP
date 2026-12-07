package com.erp.mapper;

import com.erp.entity.RetailStock;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** stock 查询 Mapper；写操作见 StockMapper。 */
@Mapper
public interface RetailStockMapper {

    RetailStock selectByDepotAndSku(@Param("depotId") Long depotId,
                                    @Param("skuId") Long skuId);

    List<RetailStock> selectBySkuIds(@Param("depotId") Long depotId,
                                     @Param("skuIds") List<Long> skuIds);

    /** 库存列表（JOIN product_sku / product），分页。 */
    List<com.erp.vo.RetailStockListVO> selectList(@Param("depotId") Long depotId,
                                                  @Param("skuKeyword") String skuKeyword,
                                                  @Param("offset") int offset,
                                                  @Param("limit") int limit);

    /** 库存列表总条数，与 selectList 的过滤条件保持一致。 */
    long countList(@Param("depotId") Long depotId,
                   @Param("skuKeyword") String skuKeyword);
}
