package com.erp.mapper;

import com.erp.dto.RetailOrderQueryDTO;
import com.erp.entity.RetailOrder;
import com.erp.vo.RetailOrderListVO;
import com.erp.vo.RetailSkuOptionVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** retail_order Mapper。 */
@Mapper
public interface RetailOrderMapper {

    List<RetailOrderListVO> selectPage(@Param("query") RetailOrderQueryDTO query,
                                       @Param("offset") int offset,
                                       @Param("size") int size);

    long countPage(@Param("query") RetailOrderQueryDTO query);

    RetailOrder selectById(@Param("id") Long id);

    /** 锁定单据，用于审核/反审核。 */
    RetailOrder selectByIdForUpdate(@Param("id") Long id);

    RetailOrder selectByClientRequestId(@Param("clientRequestId") String clientRequestId);

    /** 按原单号查原单（退货开单用）。 */
    RetailOrder selectByOrderNo(@Param("orderNo") String orderNo);

    /** 取零售价（price_type=2），单位精确优先，回落到基础单位。 */
    BigDecimal selectRetailPrice(@Param("skuId") Long skuId,
                                 @Param("unitId") Long unitId);

    /** 开单 SKU 搜索。 */
    List<RetailSkuOptionVO> searchSkuOptions(@Param("keyword") String keyword,
                                             @Param("depotId") Long depotId,
                                             @Param("limit") int limit);

    int insert(RetailOrder order);

    int update(RetailOrder order);

    int updateStatus(@Param("id") Long id,
                     @Param("fromStatus") String fromStatus,
                     @Param("toStatus") String toStatus,
                     @Param("auditBy") Long auditBy,
                     @Param("auditTime") LocalDateTime auditTime,
                     @Param("updatedBy") Long updatedBy,
                     @Param("updateTime") LocalDateTime updateTime);

    int softDelete(@Param("id") Long id,
                   @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy,
                   @Param("updateTime") LocalDateTime updateTime);

    int increaseSequence(@Param("bizType") String bizType,
                         @Param("updateTime") LocalDateTime updateTime);

    Long selectSequence(@Param("bizType") String bizType);
}
