package com.erp.service.impl;

import com.erp.dto.RetailReportQueryDTO;
import com.erp.mapper.RetailReportMapper;
import com.erp.service.RetailReportService;
import com.erp.vo.RetailReportByPayVO;
import com.erp.vo.RetailReportBySalerVO;
import com.erp.vo.RetailReportSummaryVO;
import com.erp.vo.RetailReportTrendVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RetailReportServiceImpl implements RetailReportService {

    @Resource
    private RetailReportMapper retailReportMapper;

    @Override
    public RetailReportSummaryVO summary(RetailReportQueryDTO query) {
        RetailReportSummaryVO vo = new RetailReportSummaryVO();

        Map<String, Object> r = retailReportMapper.selectRetailSummary(query);
        Map<String, Object> e = retailReportMapper.selectRetailExpect(query);
        Map<String, Object> rf = retailReportMapper.selectRefundSummary(query);
        Map<String, Object> fe = retailReportMapper.selectRefundExpect(query);

        vo.setRetailsAmount(toBigDecimal(r.get("retailsAmount")));
        vo.setRetailsQty(toBigDecimal(r.get("retailsQty")));
        vo.setOrdersCount(toLong(r.get("ordersCount")));

        vo.setRefundsAmount(toBigDecimal(rf.get("refundsAmount")));
        vo.setRefundsQty(toBigDecimal(rf.get("refundsQty")));
        vo.setReturnsCount(toLong(rf.get("returnsCount")));

        vo.setNetAmount(vo.getRetailsAmount().subtract(vo.getRefundsAmount()));
        vo.setNetQty(vo.getRetailsQty().subtract(vo.getRefundsQty()));

        if (vo.getOrdersCount() != null && vo.getOrdersCount() > 0
                && vo.getNetAmount().signum() >= 0) {
            vo.setAvgOrderAmount(vo.getNetAmount().divide(
                    BigDecimal.valueOf(vo.getOrdersCount()), 2, RoundingMode.HALF_UP));
        } else {
            vo.setAvgOrderAmount(BigDecimal.ZERO);
        }

        vo.setRetailsReceivable(toBigDecimal(e.get("retailsReceivable")));
        vo.setRefundsExpect(toBigDecimal(fe.get("refundsExpect")));

        return vo;
    }

    @Override
    public List<RetailReportTrendVO> trend(RetailReportQueryDTO query) {
        Map<LocalDate, RetailReportTrendVO> merged = new LinkedHashMap<>();
        for (RetailReportTrendVO r : retailReportMapper.selectRetailTrend(query)) {
            RetailReportTrendVO vo = new RetailReportTrendVO();
            vo.setDate(r.getDate());
            vo.setRetailsAmount(r.getRetailsAmount());
            vo.setRetailsQty(r.getRetailsQty());
            vo.setRefundsAmount(BigDecimal.ZERO);
            vo.setRefundsQty(BigDecimal.ZERO);
            vo.setNetAmount(r.getRetailsAmount() == null ? BigDecimal.ZERO : r.getRetailsAmount());
            vo.setNetQty(r.getRetailsQty() == null ? BigDecimal.ZERO : r.getRetailsQty());
            merged.put(r.getDate(), vo);
        }
        for (RetailReportTrendVO r : retailReportMapper.selectRefundTrend(query)) {
            RetailReportTrendVO vo = merged.get(r.getDate());
            if (vo == null) {
                vo = new RetailReportTrendVO();
                vo.setDate(r.getDate());
                vo.setRetailsAmount(BigDecimal.ZERO);
                vo.setRetailsQty(BigDecimal.ZERO);
                merged.put(r.getDate(), vo);
            }
            vo.setRefundsAmount(r.getRefundsAmount() == null ? BigDecimal.ZERO : r.getRefundsAmount());
            vo.setRefundsQty(r.getRefundsQty() == null ? BigDecimal.ZERO : r.getRefundsQty());
            vo.setNetAmount(vo.getRetailsAmount().subtract(vo.getRefundsAmount()));
            vo.setNetQty(vo.getRetailsQty().subtract(vo.getRefundsQty()));
        }
        return new ArrayList<>(merged.values());
    }

    @Override
    public List<RetailReportBySalerVO> bySaler(RetailReportQueryDTO query) {
        Map<Long, RetailReportBySalerVO> merged = new LinkedHashMap<>();
        for (RetailReportBySalerVO r : retailReportMapper.selectRetailBySaler(query)) {
            RetailReportBySalerVO vo = new RetailReportBySalerVO();
            vo.setSalerId(r.getSalerId());
            vo.setSalerName(r.getSalerName());
            vo.setRetailsAmount(r.getRetailsAmount() == null ? BigDecimal.ZERO : r.getRetailsAmount());
            vo.setRetailsQty(r.getRetailsQty() == null ? BigDecimal.ZERO : r.getRetailsQty());
            vo.setRefundsAmount(BigDecimal.ZERO);
            vo.setRefundsQty(BigDecimal.ZERO);
            vo.setNetAmount(vo.getRetailsAmount());
            vo.setNetQty(vo.getRetailsQty());
            vo.setOrdersCount(r.getOrdersCount() == null ? 0L : r.getOrdersCount());
            vo.setReturnsCount(0L);
            merged.put(r.getSalerId(), vo);
        }
        for (RetailReportBySalerVO r : retailReportMapper.selectRefundBySaler(query)) {
            RetailReportBySalerVO vo = merged.get(r.getSalerId());
            if (vo == null) {
                vo = new RetailReportBySalerVO();
                vo.setSalerId(r.getSalerId());
                vo.setSalerName(r.getSalerName());
                vo.setRetailsAmount(BigDecimal.ZERO);
                vo.setRetailsQty(BigDecimal.ZERO);
                vo.setOrdersCount(0L);
                merged.put(r.getSalerId(), vo);
            }
            vo.setRefundsAmount(r.getRefundsAmount() == null ? BigDecimal.ZERO : r.getRefundsAmount());
            vo.setRefundsQty(r.getRefundsQty() == null ? BigDecimal.ZERO : r.getRefundsQty());
            vo.setReturnsCount(r.getReturnsCount() == null ? 0L : r.getReturnsCount());
            vo.setNetAmount(vo.getRetailsAmount().subtract(vo.getRefundsAmount()));
            vo.setNetQty(vo.getRetailsQty().subtract(vo.getRefundsQty()));
        }
        return new ArrayList<>(merged.values());
    }

    @Override
    public Map<String, List<RetailReportByPayVO>> byPay(RetailReportQueryDTO query) {
        Map<String, List<RetailReportByPayVO>> result = new LinkedHashMap<>();
        result.put("retail", retailReportMapper.selectRetailByPay(query));
        result.put("refund", retailReportMapper.selectRefundByPay(query));
        return result;
    }

    private BigDecimal toBigDecimal(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal b) return b;
        if (o instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return new BigDecimal(o.toString());
    }

    private Long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Long l) return l;
        if (o instanceof Number n) return n.longValue();
        return Long.parseLong(o.toString());
    }
}
