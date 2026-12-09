package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.dto.ReportQueryDTO;
import com.erp.entity.Supplier;
import com.erp.mapper.ReportPurchaseMapper;
import com.erp.service.ReportPurchaseService;
import com.erp.service.SupplierService;
import com.erp.vo.PurchaseStatVO;
import com.erp.vo.SupplierStatementRecordVO;
import com.erp.vo.SupplierStatementVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportPurchaseServiceImpl implements ReportPurchaseService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    @Resource
    private ReportPurchaseMapper reportPurchaseMapper;
    @Resource
    private SupplierService supplierService;

    @Override
    public List<PurchaseStatVO> purchaseStat(ReportQueryDTO query) {
        ReportQueryDTO q = normalize(query);
        ReportSupport.checkRange(q);
        List<PurchaseStatVO> inRows = reportPurchaseMapper.selectInAgg(
                q, ReportSupport.start(q), ReportSupport.endExclusive(q));
        List<PurchaseStatVO> returnRows = reportPurchaseMapper.selectReturnAgg(
                q, ReportSupport.start(q), ReportSupport.endExclusive(q));

        Map<String, PurchaseStatVO> merged = new LinkedHashMap<>();
        for (PurchaseStatVO row : inRows) {
            fillDefaults(row);
            merged.put(key(row.getSupplierId(), row.getSkuId()), row);
        }
        for (PurchaseStatVO row : returnRows) {
            String key = key(row.getSupplierId(), row.getSkuId());
            PurchaseStatVO target = merged.get(key);
            if (target == null) {
                fillDefaults(row);
                merged.put(key, row);
                target = row;
            }
            target.setReturnQty(row.getReturnQty());
            target.setReturnAmount(row.getReturnAmount());
        }
        List<PurchaseStatVO> result = new ArrayList<>(merged.values());
        for (PurchaseStatVO row : result) {
            row.setNetQty(ReportSupport.nvl(row.getInQty()) - ReportSupport.nvl(row.getReturnQty()));
            row.setNetAmount(ReportSupport.scale2(
                    ReportSupport.nvl(row.getInAmount()).subtract(ReportSupport.nvl(row.getReturnAmount()))));
        }
        return result;
    }

    @Override
    public SupplierStatementVO supplierStatement(Long supplierId, LocalDate startDate, LocalDate endDate) {
        if (supplierId == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "供应商不能为空");
        }
        Supplier supplier = supplierService.detail(supplierId);

        ReportQueryDTO q = new ReportQueryDTO();
        q.setStartDate(startDate);
        q.setEndDate(endDate);
        ReportSupport.checkRange(q);
        LocalDate begin = startDate == null ? LocalDate.now().minusDays(29) : startDate;
        LocalDate finish = endDate == null ? LocalDate.now() : endDate;
        q.setStartDate(begin);
        q.setEndDate(finish);

        BigDecimal beginNeedPay = ReportSupport.nvl(supplier.getBeginNeedPay());
        BigDecimal before = ReportSupport.nvl(reportPurchaseMapper.selectPayableBefore(
                supplierId, ReportSupport.start(q)));
        BigDecimal opening = beginNeedPay.add(before);

        List<SupplierStatementRecordVO> records = reportPurchaseMapper.selectSupplierRecords(
                supplierId, ReportSupport.start(q), ReportSupport.endExclusive(q));
        BigDecimal running = opening;
        BigDecimal periodIn = ZERO;
        BigDecimal periodReturn = ZERO;
        for (SupplierStatementRecordVO record : records) {
            BigDecimal in = ReportSupport.nvl(record.getInAmount());
            BigDecimal ret = ReportSupport.nvl(record.getReturnAmount());
            periodIn = periodIn.add(in);
            periodReturn = periodReturn.add(ret);
            running = running.add(in).subtract(ret);
            record.setPaidAmount(ZERO);
            record.setBalance(ReportSupport.scale2(running));
        }

        SupplierStatementVO vo = new SupplierStatementVO();
        vo.setSupplierId(supplier.getId());
        vo.setSupplierName(supplier.getName());
        vo.setBeginNeedPay(ReportSupport.scale2(beginNeedPay));
        vo.setOpeningPayable(ReportSupport.scale2(opening));
        vo.setPeriodInAmount(ReportSupport.scale2(periodIn));
        vo.setPeriodReturnAmount(ReportSupport.scale2(periodReturn));
        vo.setPeriodPaidAmount(ZERO);
        vo.setClosingPayable(ReportSupport.scale2(running));
        vo.setRecords(records);
        return vo;
    }

    private void fillDefaults(PurchaseStatVO row) {
        if (row.getInQty() == null) {
            row.setInQty(0L);
        }
        if (row.getReturnQty() == null) {
            row.setReturnQty(0L);
        }
        if (row.getInAmount() == null) {
            row.setInAmount(ZERO);
        }
        if (row.getReturnAmount() == null) {
            row.setReturnAmount(ZERO);
        }
        if (row.getInTaxAmount() == null) {
            row.setInTaxAmount(ZERO);
        }
        if (row.getInBillCount() == null) {
            row.setInBillCount(0);
        }
    }

    private String key(Long supplierId, Long skuId) {
        return supplierId + ":" + skuId;
    }

    private ReportQueryDTO normalize(ReportQueryDTO query) {
        ReportQueryDTO q = query == null ? new ReportQueryDTO() : query;
        q.setKeyword(ReportSupport.trimToNull(q.getKeyword()));
        return q;
    }
}
