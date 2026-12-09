package com.erp.service;

import com.erp.dto.ReportQueryDTO;
import com.erp.vo.SaleStatVO;

import java.util.List;

/** 销售类报表：销售统计。 */
public interface ReportSaleService {

    List<SaleStatVO> saleStat(ReportQueryDTO query);
}
