package com.erp.mapper;

import com.erp.vo.WarehouseInOutReportVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 出入库汇总报表。 */
@Mapper
public interface WarehouseReportMapper {

    List<WarehouseInOutReportVO> selectInOut(@Param("depotId") Long depotId,
                                             @Param("start") LocalDateTime start,
                                             @Param("end") LocalDateTime end,
                                             @Param("keyword") String keyword);
}
