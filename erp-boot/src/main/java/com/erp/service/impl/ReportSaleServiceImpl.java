package com.erp.service.impl;

import com.erp.dto.ReportQueryDTO;
import com.erp.mapper.ReportSaleMapper;
import com.erp.service.ReportSaleService;
import com.erp.vo.SaleStatVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportSaleServiceImpl implements ReportSaleService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    @Resource
    private ReportSaleMapper reportSaleMapper;

    @Override
    public List<SaleStatVO> saleStat(ReportQueryDTO query) {
        ReportQueryDTO q = normalize(query);
        ReportSupport.checkRange(q);
        List<SaleStatVO> saleRows = reportSaleMapper.selectSaleAgg(
                q, ReportSupport.start(q), ReportSupport.endExclusive(q));
        List<SaleStatVO> returnRows = reportSaleMapper.selectReturnAgg(
                q, ReportSupport.start(q), ReportSupport.endExclusive(q));

        Map<Long, SaleStatVO> merged = new LinkedHashMap<>();
        for (SaleStatVO row : saleRows) {
            fillDefaults(row);
            merged.put(row.getSkuId(), row);
        }
        for (SaleStatVO row : returnRows) {
            SaleStatVO target = merged.get(row.getSkuId());
            if (target == null) {
                fillDefaults(row);
                merged.put(row.getSkuId(), row);
                target = row;
            }
            target.setReturnQty(row.getReturnQty());
            target.setReturnAmount(row.getReturnAmount());
            target.setReturnTaxTotal(row.getReturnTaxTotal());
        }
        List<SaleStatVO> result = new ArrayList<>(merged.values());
        for (SaleStatVO row : result) {
            row.setNetQty(ReportSupport.nvl(row.getSaleQty()) - ReportSupport.nvl(row.getReturnQty()));
            row.setNetAmount(ReportSupport.scale2(
                    ReportSupport.nvl(row.getSaleAmount()).subtract(ReportSupport.nvl(row.getReturnAmount()))));
        }
        return result;
    }

    private void fillDefaults(SaleStatVO row) {
        if (row.getSaleQty() == null) {
            row.setSaleQty(0L);
        }
        if (row.getReturnQty() == null) {
            row.setReturnQty(0L);
        }
        if (row.getSaleAmount() == null) {
            row.setSaleAmount(ZERO);
        }
        if (row.getReturnAmount() == null) {
            row.setReturnAmount(ZERO);
        }
        if (row.getSaleTaxTotal() == null) {
            row.setSaleTaxTotal(ZERO);
        }
        if (row.getReturnTaxTotal() == null) {
            row.setReturnTaxTotal(ZERO);
        }
        if (row.getOrderCount() == null) {
            row.setOrderCount(0);
        }
    }

    private ReportQueryDTO normalize(ReportQueryDTO query) {
        ReportQueryDTO q = query == null ? new ReportQueryDTO() : query;
        q.setKeyword(ReportSupport.trimToNull(q.getKeyword()));
        return q;
    }
}
