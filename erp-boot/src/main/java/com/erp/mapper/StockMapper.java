package com.erp.mapper;

import com.erp.entity.RetailStock;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** stock 写操作，只给 StockService 使用；查询类 SQL 仍在 RetailStockMapper。 */
@Mapper
public interface StockMapper {

    /** 确保库存行存在；不存在则按 product_sku 补一条 0 行。 */
    int ensureRow(@Param("depotId") Long depotId,
                  @Param("skuId") Long skuId,
                  @Param("updateTime") LocalDateTime updateTime);

    /** 入库：加数量、加金额并重算移动加权均价。 */
    int increase(@Param("depotId") Long depotId,
                 @Param("skuId") Long skuId,
                 @Param("baseQty") Long baseQty,
                 @Param("costAmount") BigDecimal costAmount,
                 @Param("updateTime") LocalDateTime updateTime);

    /** 入库（关闭移动加权平均时）：只加数量与金额，不改均价。 */
    int increaseKeepAvgCost(@Param("depotId") Long depotId,
                            @Param("skuId") Long skuId,
                            @Param("baseQty") Long baseQty,
                            @Param("costAmount") BigDecimal costAmount,
                            @Param("updateTime") LocalDateTime updateTime);

    /** 出库：条件更新防超卖；costAmount 为空时按当前均价结转。返回 0 表示库存不足。 */
    int decrease(@Param("depotId") Long depotId,
                 @Param("skuId") Long skuId,
                 @Param("baseQty") Long baseQty,
                 @Param("costAmount") BigDecimal costAmount,
                 @Param("updateTime") LocalDateTime updateTime);

    /** 出库（允许负库存时）：不校验可用数量，数量可为负。返回 0 表示库存行不存在。 */
    int decreaseAllowNegative(@Param("depotId") Long depotId,
                              @Param("skuId") Long skuId,
                              @Param("baseQty") Long baseQty,
                              @Param("costAmount") BigDecimal costAmount,
                              @Param("updateTime") LocalDateTime updateTime);

    /** 期初/调整：直接设定目标数量与目标金额。返回 0 表示库存行不存在。 */
    int adjust(@Param("depotId") Long depotId,
               @Param("skuId") Long skuId,
               @Param("targetQty") Long targetQty,
               @Param("targetAmount") BigDecimal targetAmount,
               @Param("updateTime") LocalDateTime updateTime);

    RetailStock selectByDepotAndSku(@Param("depotId") Long depotId,
                                    @Param("skuId") Long skuId);
}
