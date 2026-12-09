package com.erp.service;

import com.erp.dto.ReportQueryDTO;
import com.erp.vo.AccountStatVO;

import java.util.List;

/** 资金类报表：账户统计。 */
public interface ReportFinanceService {

    List<AccountStatVO> accountStat(ReportQueryDTO query);
}
