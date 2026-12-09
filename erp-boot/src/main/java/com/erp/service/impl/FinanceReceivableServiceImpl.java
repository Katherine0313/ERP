package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.FinanceReceivableQueryDTO;
import com.erp.entity.FinanceReceivable;
import com.erp.entity.SaleOrder;
import com.erp.entity.SaleReturn;
import com.erp.mapper.FinanceReceivableMapper;
import com.erp.mapper.FinanceSettlementMapper;
import com.erp.mapper.SaleOrderMapper;
import com.erp.mapper.SaleReturnMapper;
import com.erp.service.FinanceReceivableService;
import com.erp.vo.CustomerFinanceStatementRecordVO;
import com.erp.vo.CustomerFinanceStatementVO;
import com.erp.vo.FinanceReceivableDetailVO;
import com.erp.vo.FinanceReceivableReconciliationVO;
import com.erp.vo.FinanceReceivableVO;
import com.erp.vo.FinanceSettlementVO;
import com.erp.vo.SaleOrderFinanceVO;
import com.erp.vo.SaleOrderPaymentVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class FinanceReceivableServiceImpl implements FinanceReceivableService {

    private static final String SOURCE_SALES_ORDER = "SALES_ORDER";

    @Resource
    private FinanceReceivableMapper financeReceivableMapper;
    @Resource
    private FinanceSettlementMapper financeSettlementMapper;
    @Resource
    private SaleOrderMapper saleOrderMapper;
    @Resource
    private SaleReturnMapper saleReturnMapper;

    @Override
    public void onSalesOrderAudit(SaleOrder order) {
        BigDecimal orderAmount = amount(order.getFinalAmount());
        FinanceReceivable receivable = financeReceivableMapper.selectBySourceForUpdate(SOURCE_SALES_ORDER, order.getId());
        LocalDateTime now = LocalDateTime.now();
        Long adminId = AdminContext.getAdminId();
        if (receivable == null) {
            receivable = new FinanceReceivable();
            receivable.setCustomerId(order.getCustomerId());
            receivable.setSourceType(SOURCE_SALES_ORDER);
            receivable.setSourceId(order.getId());
            receivable.setSourceNo(order.getOrderNo());
            receivable.setDataOrigin("NORMAL");
            receivable.setOrderAmount(orderAmount);
            receivable.setReturnAmount(BigDecimal.ZERO);
            receivable.setReceivedAmount(BigDecimal.ZERO);
            receivable.setRefundAmount(BigDecimal.ZERO);
            receivable.setReceivableStatus("ACTIVE");
            receivable.setVersion(0);
            receivable.setCreatedBy(adminId);
            receivable.setUpdatedBy(adminId);
            receivable.setCreateTime(now);
            receivable.setUpdateTime(now);
            financeReceivableMapper.insert(receivable);
        } else if ("CANCELLED".equals(receivable.getReceivableStatus()) && "NORMAL".equals(receivable.getDataOrigin())) {
            if (financeReceivableMapper.activateAndSetAmounts(receivable.getId(), orderAmount,
                    order.getOrderNo(), order.getCustomerId(), now, adminId, now) == 0) {
                throw new BusinessException(HttpStatus.CONFLICT, "销售应收状态已变更，请刷新后重试");
            }
        } else if ("ACTIVE".equals(receivable.getReceivableStatus())) {
            financeReceivableMapper.updateActiveAmounts(receivable.getId(), orderAmount,
                    order.getOrderNo(), order.getCustomerId(), now, adminId, now);
        } else {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "历史/迁移应收不能通过审核重新激活");
        }
    }

    @Override
    public void onSalesOrderUnaudit(Long orderId) {
        FinanceReceivable receivable = financeReceivableMapper.selectBySourceForUpdate(SOURCE_SALES_ORDER, orderId);
        if (receivable == null) {
            return;
        }
        if (!"NORMAL".equals(receivable.getDataOrigin())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "历史/迁移应收不能反审核");
        }
        if (financeReceivableMapper.countEffectiveSettlementBySource(SOURCE_SALES_ORDER, orderId) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "存在有效核销记录，不能反审核销售订单");
        }
        BigDecimal auditedReturn = saleReturnMapper.selectAuditedTotalAmount(orderId);
        if (auditedReturn != null && auditedReturn.compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "存在已审核退货，不能反审核销售订单");
        }
        financeReceivableMapper.cancel(SOURCE_SALES_ORDER, orderId, AdminContext.getAdminId(), LocalDateTime.now());
    }

    @Override
    public void onSalesReturnAudit(SaleReturn saleReturn) {
        FinanceReceivable receivable = financeReceivableMapper.selectBySourceForUpdate(SOURCE_SALES_ORDER, saleReturn.getSourceOrderId());
        if (receivable == null || !"ACTIVE".equals(receivable.getReceivableStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "源销售订单不存在有效应收，不能审核退货");
        }
        BigDecimal returnAmount = amount(saleReturn.getFinalAmount());
        if (financeReceivableMapper.applyReturn(receivable.getId(), returnAmount,
                AdminContext.getAdminId(), LocalDateTime.now()) == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "退货金额超过可退金额");
        }
    }

    @Override
    public void onSalesReturnVoid(SaleReturn saleReturn) {
        FinanceReceivable receivable = financeReceivableMapper.selectBySourceForUpdate(SOURCE_SALES_ORDER, saleReturn.getSourceOrderId());
        if (receivable == null) {
            return;
        }
        BigDecimal returnAmount = amount(saleReturn.getFinalAmount());
        if (financeReceivableMapper.reverseReturn(receivable.getId(), returnAmount,
                AdminContext.getAdminId(), LocalDateTime.now()) == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "退货回退金额异常");
        }
    }

    @Override
    public PageResult<FinanceReceivableVO> page(FinanceReceivableQueryDTO query) {
        if (query.getPageNum() == null || query.getPageNum() < 1) {
            query.setPageNum(1);
        }
        if (query.getPageSize() == null || query.getPageSize() < 1) {
            query.setPageSize(20);
        } else if (query.getPageSize() > 100) {
            query.setPageSize(100);
        }
        int offset = (query.getPageNum() - 1) * query.getPageSize();
        long total = financeReceivableMapper.countPage(query);
        List<FinanceReceivableVO> records = financeReceivableMapper.selectPage(query, offset, query.getPageSize());
        return PageResult.of(total, records);
    }

    @Override
    public List<FinanceReceivableVO> open(Long customerId, String balanceSign) {
        if (customerId == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "客户不能为空");
        }
        if (!"POSITIVE".equals(balanceSign) && !"NEGATIVE".equals(balanceSign)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "余额方向不合法");
        }
        return financeReceivableMapper.selectOpenByCustomer(customerId, balanceSign);
    }

    @Override
    public FinanceReceivableDetailVO detail(Long id) {
        FinanceReceivable receivable = financeReceivableMapper.selectById(id);
        if (receivable == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "应收单不存在");
        }
        FinanceReceivableDetailVO vo = new FinanceReceivableDetailVO();
        vo.setId(receivable.getId());
        vo.setCustomerId(receivable.getCustomerId());
        vo.setSourceType(receivable.getSourceType());
        vo.setSourceId(receivable.getSourceId());
        vo.setSourceNo(receivable.getSourceNo());
        vo.setDataOrigin(receivable.getDataOrigin());
        vo.setReceivableStatus(receivable.getReceivableStatus());
        vo.setOrderAmount(receivable.getOrderAmount());
        vo.setReturnAmount(receivable.getReturnAmount());
        vo.setReceivedAmount(receivable.getReceivedAmount());
        vo.setRefundAmount(receivable.getRefundAmount());
        vo.setBalance(balance(receivable));
        List<FinanceSettlementVO> settlements = new ArrayList<>();
        vo.setSettlements(settlements);
        return vo;
    }

    @Override
    public SaleOrderFinanceVO salesOrderFinance(Long orderId) {
        SaleOrder order = saleOrderMapper.selectById(orderId);
        SaleOrderFinanceVO vo = new SaleOrderFinanceVO();
        vo.setPayments(new ArrayList<>());
        if (order == null) {
            vo.setOrderAmount(BigDecimal.ZERO);
            vo.setReceivedAmount(BigDecimal.ZERO);
            vo.setDebtAmount(BigDecimal.ZERO);
            vo.setRefundDueAmount(BigDecimal.ZERO);
            vo.setDepositAmount(BigDecimal.ZERO);
            return vo;
        }
        FinanceReceivable receivable = financeReceivableMapper.selectBySource(SOURCE_SALES_ORDER, orderId);
        BigDecimal orderAmount = receivable != null ? receivable.getOrderAmount() : amount(order.getFinalAmount());
        BigDecimal received = receivable != null ? receivable.getReceivedAmount() : BigDecimal.ZERO;
        BigDecimal refund = receivable != null ? receivable.getRefundAmount() : BigDecimal.ZERO;
        BigDecimal balance = orderAmount.subtract(BigDecimal.ZERO).subtract(received).add(refund);
        if (receivable != null) {
            balance = balance(receivable);
        }
        List<SaleOrderPaymentVO> payments = financeReceivableMapper.selectPaymentsBySalesOrder(orderId);
        vo.setOrderAmount(orderAmount);
        vo.setReceivedAmount(received);
        vo.setDebtAmount(balance.max(BigDecimal.ZERO));
        vo.setRefundDueAmount(balance.negate().max(BigDecimal.ZERO));
        vo.setDepositAmount(amount(order.getDepositAmount()));
        vo.setPayType(order.getPayType());
        vo.setPayments(payments == null ? new ArrayList<>() : payments);
        return vo;
    }

    @Override
    public CustomerFinanceStatementVO customerStatement(Long customerId, LocalDate dateStart, LocalDate dateEnd) {
        if (customerId == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "客户不能为空");
        }
        CustomerFinanceStatementVO vo = new CustomerFinanceStatementVO();
        vo.setSummary(financeReceivableMapper.selectCustomerSummary(customerId));
        List<CustomerFinanceStatementRecordVO> records =
                financeReceivableMapper.selectCustomerStatementRecords(customerId, dateStart, dateEnd);
        BigDecimal opening = dateStart == null ? BigDecimal.ZERO
                : amount(financeReceivableMapper.selectCustomerOpeningBalance(customerId, dateStart));
        BigDecimal running = opening;
        for (CustomerFinanceStatementRecordVO record : records) {
            running = running.add(amount(record.getOrderAmount()))
                    .subtract(amount(record.getReturnAmount()))
                    .subtract(amount(record.getReceivedAmount()))
                    .add(amount(record.getRefundAmount()));
            record.setBalance(running);
        }
        vo.setRecords(records);
        return vo;
    }

    @Override
    public List<FinanceReceivableReconciliationVO> reconcile() {
        return financeReceivableMapper.selectReconciliationRows();
    }

    private BigDecimal balance(FinanceReceivable receivable) {
        return amount(receivable.getOrderAmount())
                .subtract(amount(receivable.getReturnAmount()))
                .subtract(amount(receivable.getReceivedAmount()))
                .add(amount(receivable.getRefundAmount()));
    }

    private BigDecimal amount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }
}
