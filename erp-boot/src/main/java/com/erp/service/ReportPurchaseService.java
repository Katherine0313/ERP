package com.erp.service;

import com.erp.dto.ReportQueryDTO;
import com.erp.vo.PurchaseStatVO;
import com.erp.vo.SupplierStatementVO;

import java.time.LocalDate;
import java.util.List;

/** 采购类报表：采购统计、供应商对账。 */
public interface ReportPurchaseService {

    List<PurchaseStatVO> purchaseStat(ReportQueryDTO query);

    SupplierStatementVO supplierStatement(Long supplierId, LocalDate startDate, LocalDate endDate);
}
