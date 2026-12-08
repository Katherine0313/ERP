package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.WarehouseStockAdjustDTO;
import com.erp.dto.WarehouseStockFlowQueryDTO;
import com.erp.dto.WarehouseStockPolicyDTO;
import com.erp.dto.WarehouseStockQueryDTO;
import com.erp.vo.WarehouseInOutReportVO;
import com.erp.vo.WarehouseStockFlowVO;
import com.erp.vo.WarehouseStockSummaryVO;
import com.erp.vo.WarehouseStockVO;
import com.erp.vo.WarehouseWarningVO;

import java.time.LocalDateTime;
import java.util.List;

/** 仓储库存查询、策略与报表。 */
public interface WarehouseStockService {

    PageResult<WarehouseStockVO> page(WarehouseStockQueryDTO query);

    List<WarehouseStockSummaryVO> summary();

    PageResult<WarehouseStockFlowVO> flowPage(WarehouseStockFlowQueryDTO query);

    List<WarehouseStockVO> snapshot(Long depotId);

    void setPolicy(WarehouseStockPolicyDTO dto);

    void adjust(WarehouseStockAdjustDTO dto);

    List<WarehouseWarningVO> warning();

    List<WarehouseInOutReportVO> inOutReport(Long depotId, LocalDateTime start,
                                             LocalDateTime end, String keyword);
}
