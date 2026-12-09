package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.ReportFlowQueryDTO;
import com.erp.dto.ReportQueryDTO;
import com.erp.vo.InOutStatVO;
import com.erp.vo.StockFlowDetailVO;
import com.erp.vo.StockFlowSummaryVO;
import com.erp.vo.TransferDetailVO;

import java.util.List;

/** 库存类报表：进销存、出入库明细/汇总、调拨明细。 */
public interface ReportStockService {

    List<InOutStatVO> inOutStat(ReportQueryDTO query);

    PageResult<StockFlowDetailVO> flowDetail(ReportFlowQueryDTO query);

    List<StockFlowSummaryVO> flowSummary(ReportFlowQueryDTO query);

    PageResult<TransferDetailVO> transferDetail(ReportQueryDTO query);
}
