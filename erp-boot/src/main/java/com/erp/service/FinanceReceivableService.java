package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.FinanceReceivableQueryDTO;
import com.erp.entity.SaleOrder;
import com.erp.entity.SaleReturn;
import com.erp.vo.CustomerFinanceStatementVO;
import com.erp.vo.FinanceReceivableDetailVO;
import com.erp.vo.FinanceReceivableReconciliationVO;
import com.erp.vo.FinanceReceivableVO;
import com.erp.vo.SaleOrderFinanceVO;

import java.time.LocalDate;
import java.util.List;

/** 销售应收服务。 */
public interface FinanceReceivableService {

    void onSalesOrderAudit(SaleOrder order);

    void onSalesOrderUnaudit(Long orderId);

    void onSalesReturnAudit(SaleReturn saleReturn);

    void onSalesReturnVoid(SaleReturn saleReturn);

    PageResult<FinanceReceivableVO> page(FinanceReceivableQueryDTO query);

    List<FinanceReceivableVO> open(Long customerId, String balanceSign);

    FinanceReceivableDetailVO detail(Long id);

    SaleOrderFinanceVO salesOrderFinance(Long orderId);

    CustomerFinanceStatementVO customerStatement(Long customerId, LocalDate dateStart, LocalDate dateEnd);

    List<FinanceReceivableReconciliationVO> reconcile();
}
