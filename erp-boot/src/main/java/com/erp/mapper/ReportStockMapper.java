package com.erp.mapper;

import com.erp.dto.ReportFlowQueryDTO;
import com.erp.dto.ReportQueryDTO;
import com.erp.vo.InOutStatVO;
import com.erp.vo.StockFlowDetailVO;
import com.erp.vo.StockFlowSummaryVO;
import com.erp.vo.TransferDetailVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 库存类报表查询。 */
@Mapper
public interface ReportStockMapper {

    List<InOutStatVO> selectInOutStat(@Param("q") ReportQueryDTO query,
                                      @Param("start") LocalDateTime start,
                                      @Param("end") LocalDateTime end);

    List<StockFlowDetailVO> selectFlowDetail(@Param("q") ReportFlowQueryDTO query,
                                             @Param("start") LocalDateTime start,
                                             @Param("end") LocalDateTime end,
                                             @Param("offset") int offset,
                                             @Param("size") int size);

    long countFlowDetail(@Param("q") ReportFlowQueryDTO query,
                         @Param("start") LocalDateTime start,
                         @Param("end") LocalDateTime end);

    List<StockFlowSummaryVO> selectFlowSummary(@Param("q") ReportFlowQueryDTO query,
                                               @Param("start") LocalDateTime start,
                                               @Param("end") LocalDateTime end);

    List<TransferDetailVO> selectTransferDetail(@Param("q") ReportQueryDTO query,
                                                @Param("start") LocalDateTime start,
                                                @Param("end") LocalDateTime end,
                                                @Param("offset") int offset,
                                                @Param("size") int size);

    long countTransferDetail(@Param("q") ReportQueryDTO query,
                             @Param("start") LocalDateTime start,
                             @Param("end") LocalDateTime end);
}
