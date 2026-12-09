package com.erp.mapper;

import com.erp.dto.ReportQueryDTO;
import com.erp.vo.SaleStatVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 销售类报表查询。 */
@Mapper
public interface ReportSaleMapper {

    /** 销售出库聚合（SKU） */
    List<SaleStatVO> selectSaleAgg(@Param("q") ReportQueryDTO query,
                                   @Param("start") LocalDateTime start,
                                   @Param("end") LocalDateTime end);

    /** 销售退货聚合（SKU） */
    List<SaleStatVO> selectReturnAgg(@Param("q") ReportQueryDTO query,
                                     @Param("start") LocalDateTime start,
                                     @Param("end") LocalDateTime end);
}
