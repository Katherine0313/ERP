package com.erp.service.impl;

import com.erp.dto.ReportQueryDTO;
import com.erp.mapper.ReportFinanceMapper;
import com.erp.service.ReportFinanceService;
import com.erp.vo.AccountStatVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ReportFinanceServiceImpl implements ReportFinanceService {

    @Resource
    private ReportFinanceMapper reportFinanceMapper;

    @Override
    public List<AccountStatVO> accountStat(ReportQueryDTO query) {
        ReportQueryDTO q = query == null ? new ReportQueryDTO() : query;
        ReportSupport.checkRange(q);
        List<AccountStatVO> records = reportFinanceMapper.selectAccountStat(
                q, ReportSupport.start(q), ReportSupport.endExclusive(q));
        for (AccountStatVO row : records) {
            BigDecimal opening = ReportSupport.nvl(row.getOpeningAmount());
            BigDecimal in = ReportSupport.nvl(row.getInAmount());
            BigDecimal out = ReportSupport.nvl(row.getOutAmount());
            BigDecimal closing = opening.add(in).subtract(out);
            row.setClosingAmount(ReportSupport.scale2(closing));
            row.setDiffAmount(ReportSupport.scale2(
                    ReportSupport.nvl(row.getBalance()).subtract(closing)));
            if (row.getFlowCount() == null) {
                row.setFlowCount(0);
            }
        }
        return records;
    }
}
