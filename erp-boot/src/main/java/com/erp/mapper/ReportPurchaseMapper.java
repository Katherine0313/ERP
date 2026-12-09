package com.erp.mapper;

import com.erp.dto.ReportQueryDTO;
import com.erp.vo.PurchaseStatVO;
import com.erp.vo.SupplierStatementRecordVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 采购类报表查询。 */
@Mapper
public interface ReportPurchaseMapper {

    /** 采购入库聚合（供应商 × SKU） */
    List<PurchaseStatVO> selectInAgg(@Param("q") ReportQueryDTO query,
                                     @Param("start") LocalDateTime start,
                                     @Param("end") LocalDateTime end);

    /** 采购退货聚合（供应商 × SKU） */
    List<PurchaseStatVO> selectReturnAgg(@Param("q") ReportQueryDTO query,
                                         @Param("start") LocalDateTime start,
                                         @Param("end") LocalDateTime end);

    /** 期间开始前累计应付（入库 - 退货） */
    BigDecimal selectPayableBefore(@Param("supplierId") Long supplierId,
                                   @Param("start") LocalDateTime start);

    List<SupplierStatementRecordVO> selectSupplierRecords(@Param("supplierId") Long supplierId,
                                                          @Param("start") LocalDateTime start,
                                                          @Param("end") LocalDateTime end);
}
