package com.erp.service;

import com.erp.dto.RetailReportQueryDTO;
import com.erp.vo.RetailReportByPayVO;
import com.erp.vo.RetailReportBySalerVO;
import com.erp.vo.RetailReportSummaryVO;
import com.erp.vo.RetailReportTrendVO;

import java.util.List;

/** 零售统计。 */
public interface RetailReportService {

    RetailReportSummaryVO summary(RetailReportQueryDTO query);

    /** 按日趋势（已合并零售 + 退货，净额已算好） */
    List<RetailReportTrendVO> trend(RetailReportQueryDTO query);

    /** 按收银员（已合并零售 + 退货，净额已算好） */
    List<RetailReportBySalerVO> bySaler(RetailReportQueryDTO query);

    /** 按收款方式段 + 退款方式段 */
    java.util.Map<String, List<RetailReportByPayVO>> byPay(RetailReportQueryDTO query);
}
