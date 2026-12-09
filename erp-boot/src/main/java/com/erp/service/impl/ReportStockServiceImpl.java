package com.erp.service.impl;

import com.erp.common.result.PageResult;
import com.erp.dto.ReportFlowQueryDTO;
import com.erp.dto.ReportQueryDTO;
import com.erp.mapper.ReportStockMapper;
import com.erp.service.ReportStockService;
import com.erp.vo.InOutStatVO;
import com.erp.vo.StockFlowDetailVO;
import com.erp.vo.StockFlowSummaryVO;
import com.erp.vo.TransferDetailVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ReportStockServiceImpl implements ReportStockService {

    private static final Set<String> GROUP_BY = Set.of("SKU", "PRODUCT", "CATEGORY", "DEPOT");

    @Resource
    private ReportStockMapper reportStockMapper;

    @Override
    public List<InOutStatVO> inOutStat(ReportQueryDTO query) {
        ReportQueryDTO q = normalize(query);
        ReportSupport.checkRange(q);
        LocalDateTime start = ReportSupport.start(q);
        LocalDateTime end = ReportSupport.endExclusive(q);
        return reportStockMapper.selectInOutStat(q, start, end);
    }

    @Override
    public PageResult<StockFlowDetailVO> flowDetail(ReportFlowQueryDTO query) {
        ReportFlowQueryDTO q = normalizeFlow(query);
        ReportSupport.checkRange(q);
        LocalDateTime start = ReportSupport.start(q);
        LocalDateTime end = ReportSupport.endExclusive(q);
        long total = reportStockMapper.countFlowDetail(q, start, end);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        int pageNum = ReportSupport.pageNum(q);
        int pageSize = ReportSupport.pageSize(q);
        List<StockFlowDetailVO> records = reportStockMapper.selectFlowDetail(
                q, start, end, (pageNum - 1) * pageSize, pageSize);
        return PageResult.of(total, records);
    }

    @Override
    public List<StockFlowSummaryVO> flowSummary(ReportFlowQueryDTO query) {
        ReportFlowQueryDTO q = normalizeFlow(query);
        ReportSupport.checkRange(q);
        return reportStockMapper.selectFlowSummary(
                q, ReportSupport.start(q), ReportSupport.endExclusive(q));
    }

    @Override
    public PageResult<TransferDetailVO> transferDetail(ReportQueryDTO query) {
        ReportQueryDTO q = normalize(query);
        ReportSupport.checkRange(q);
        LocalDateTime start = ReportSupport.start(q);
        LocalDateTime end = ReportSupport.endExclusive(q);
        long total = reportStockMapper.countTransferDetail(q, start, end);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        int pageNum = ReportSupport.pageNum(q);
        int pageSize = ReportSupport.pageSize(q);
        List<TransferDetailVO> records = reportStockMapper.selectTransferDetail(
                q, start, end, (pageNum - 1) * pageSize, pageSize);
        return PageResult.of(total, records);
    }

    private ReportQueryDTO normalize(ReportQueryDTO query) {
        ReportQueryDTO q = query == null ? new ReportQueryDTO() : query;
        q.setKeyword(ReportSupport.trimToNull(q.getKeyword()));
        q.setGroupBy(normalizeGroupBy(q.getGroupBy()));
        return q;
    }

    private ReportFlowQueryDTO normalizeFlow(ReportFlowQueryDTO query) {
        ReportFlowQueryDTO q = query == null ? new ReportFlowQueryDTO() : query;
        q.setKeyword(ReportSupport.trimToNull(q.getKeyword()));
        q.setBizType(ReportSupport.trimToNull(q.getBizType()));
        ReportSupport.requireDirection(q.getDirection());
        return q;
    }

    private String normalizeGroupBy(String groupBy) {
        String value = ReportSupport.trimToNull(groupBy);
        if (value == null) {
            return "SKU";
        }
        String upper = value.toUpperCase(Locale.ROOT);
        if (!GROUP_BY.contains(upper)) {
            throw ReportSupport.badRequest("分组维度只能是 SKU / PRODUCT / CATEGORY / DEPOT");
        }
        return upper;
    }
}
