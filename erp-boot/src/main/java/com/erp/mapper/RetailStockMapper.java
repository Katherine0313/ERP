package com.erp.mapper;

import com.erp.entity.RetailStock;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** retail_stock Mapper。 */
@Mapper
public interface RetailStockMapper {

    /** 条件扣减；返回 0 表示库存不足或库存行不存在。 */
    int deduct(@Param("depotId") Long depotId,
               @Param("skuId") Long skuId,
               @Param("baseQty") BigDecimal baseQty,
               @Param("updateTime") LocalDateTime updateTime);

    /** 条件扣减，同时按给定 costAmount 扣减 amount（退货反审核用）。 */
    int deductWithCost(@Param("depotId") Long depotId,
                       @Param("skuId") Long skuId,
                       @Param("baseQty") BigDecimal baseQty,
                       @Param("costAmount") BigDecimal costAmount,
                       @Param("updateTime") LocalDateTime updateTime);

    /** 回补库存。 */
    int add(@Param("depotId") Long depotId,
            @Param("skuId") Long skuId,
            @Param("baseQty") BigDecimal baseQty,
            @Param("costAmount") BigDecimal costAmount,
            @Param("updateTime") LocalDateTime updateTime);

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

    /** 调整到指定数量与金额；返回 0 表示 sku 库存行不存在（需先 insert）。 */
    int adjust(@Param("depotId") Long depotId,
               @Param("skuId") Long skuId,
               @Param("targetQty") BigDecimal targetQty,
               @Param("targetAmount") BigDecimal targetAmount,
               @Param("updateTime") LocalDateTime updateTime);

    /** 确保库存行存在；不存在则 insert 一条空行。 */
    int ensureRow(@Param("depotId") Long depotId,
                  @Param("skuId") Long skuId,
                  @Param("updateTime") LocalDateTime updateTime);
}
