package com.erp.mapper;

import com.erp.dto.SaleReturnQueryDTO;
import com.erp.entity.SaleReturn;
import com.erp.vo.SaleReturnExportItemVO;
import com.erp.vo.SaleReturnListVO;
import com.erp.vo.SaleReturnSourceQtyVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** sales_return Mapper。 */
@Mapper
public interface SaleReturnMapper {

    List<SaleReturnListVO> selectPage(@Param("query") SaleReturnQueryDTO query,
                                      @Param("offset") int offset,
                                      @Param("size") int size);

    long countPage(@Param("query") SaleReturnQueryDTO query);

    SaleReturn selectById(@Param("id") Long id);

    SaleReturn selectBySourceRefundNo(@Param("sourceType") String sourceType,
                                      @Param("sourceRefundNo") String sourceRefundNo);

    List<SaleReturnListVO> selectBySourceOrderId(@Param("sourceOrderId") Long sourceOrderId);

    int insert(SaleReturn saleReturn);

    int update(SaleReturn saleReturn);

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

    List<SaleReturnSourceQtyVO> selectAuditedQtyBySourceItemIds(
            @Param("sourceOrderId") Long sourceOrderId,
            @Param("sourceItemIds") List<Long> sourceItemIds);

    BigDecimal selectAuditedTotalAmount(@Param("sourceOrderId") Long sourceOrderId);

    BigDecimal selectAuditedTotalQty(@Param("sourceOrderId") Long sourceOrderId);

    List<SaleReturnListVO> selectExportList(@Param("query") SaleReturnQueryDTO query);

    List<SaleReturnExportItemVO> selectExportItems(@Param("query") SaleReturnQueryDTO query);
}
