package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.dto.FinanceSettlementApplyDTO;
import com.erp.dto.SettlementItemDTO;
import com.erp.entity.FinanceBill;
import com.erp.entity.FinanceReceivable;
import com.erp.entity.FinanceSettlement;
import com.erp.mapper.FinanceBillMapper;
import com.erp.mapper.FinanceReceivableMapper;
import com.erp.mapper.FinanceSettlementMapper;
import com.erp.service.FinanceNumberService;
import com.erp.service.FinanceSettlementService;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class FinanceSettlementServiceImpl implements FinanceSettlementService {

    @Resource
    private FinanceBillMapper financeBillMapper;
    @Resource
    private FinanceReceivableMapper financeReceivableMapper;
    @Resource
    private FinanceSettlementMapper financeSettlementMapper;
    @Resource
    private FinanceNumberService financeNumberService;

    @Override
    @Transactional
    public void apply(FinanceSettlementApplyDTO dto) {
        apply(dto.getBillId(), dto.getSettlements(), LocalDateTime.now(), "手工补核销");
    }

    @Override
    @Transactional
    public void apply(Long billId, List<SettlementItemDTO> items, LocalDateTime bizDate, String remark) {
        if (items == null || items.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "核销明细不能为空");
        }
        FinanceBill bill = financeBillMapper.selectByIdForUpdate(billId);
        if (bill == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "资金单不存在");
        }
        if (!"1".equals(bill.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "只有已审核资金单可以核销");
        }
        if (!"RECEIPT".equals(bill.getBillType()) && !"REFUND".equals(bill.getBillType())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "只有收退款单可以核销");
        }
        List<SettlementItemDTO> sorted = items.stream()
                .sorted(Comparator.comparing(SettlementItemDTO::getReceivableId))
                .toList();
        BigDecimal total = BigDecimal.ZERO;
        Set<Long> receivableIds = new HashSet<>();
        for (SettlementItemDTO item : sorted) {
            BigDecimal amount = amount(item.getAmount());
            if (!receivableIds.add(item.getReceivableId())) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "同一应收单不能重复核销");
            }
            FinanceReceivable receivable = financeReceivableMapper.selectByIdForUpdate(item.getReceivableId());
            if (receivable == null) {
                throw new BusinessException(HttpStatus.NOT_FOUND, "应收单不存在");
            }
            if (!bill.getCustomerId().equals(receivable.getCustomerId())) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "应收单客户与资金单客户不一致");
            }
            if (!"ACTIVE".equals(receivable.getReceivableStatus())) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "应收单状态不允许核销");
            }
            BigDecimal balance = receivable.getOrderAmount().subtract(receivable.getReturnAmount())
                    .subtract(receivable.getReceivedAmount()).add(receivable.getRefundAmount());
            if ("RECEIPT".equals(bill.getBillType())) {
                if (balance.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "应收单没有可核销余额");
                }
                if (financeReceivableMapper.applyReceipt(receivable.getId(), amount,
                        AdminContext.getAdminId(), LocalDateTime.now()) == 0) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "核销金额超过可收余额");
                }
            } else {
                if (balance.compareTo(BigDecimal.ZERO) >= 0) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "应收单没有可退余额");
                }
                if (financeReceivableMapper.applyRefund(receivable.getId(), amount,
                        AdminContext.getAdminId(), LocalDateTime.now()) == 0) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "核销金额超过可退余额");
                }
            }
            insertSettlement(bill, receivable, amount, bizDate, remark);
            total = total.add(amount);
        }
        if ("RECEIPT".equals(bill.getBillType()) && total.compareTo(bill.getTotalAmount()) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "核销金额不能超过收款金额");
        }
        if ("REFUND".equals(bill.getBillType()) && total.compareTo(bill.getTotalAmount()) != 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "退款核销金额必须等于退款金额");
        }
    }

    @Override
    @Transactional
    public void reverse(Long settlementId) {
        FinanceSettlement original = financeSettlementMapper.selectByIdForUpdate(settlementId);
        if (original == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "核销记录不存在");
        }
        if (!"APPLY".equals(original.getAction())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "只有核销记录可以取消");
        }
        if (original.getOriginalSettlementId() != null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "反向核销记录不能再次取消");
        }
        if (financeSettlementMapper.countReversalByOriginal(original.getId()) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该核销记录已取消");
        }
        FinanceBill bill = financeBillMapper.selectByIdForUpdate(original.getBillId());
        if (bill == null || !"1".equals(bill.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "资金单已冲销或作废，不能单独取消核销");
        }
        FinanceReceivable receivable = financeReceivableMapper.selectByIdForUpdate(original.getReceivableId());
        if (receivable == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "应收单不存在");
        }
        if ("RECEIPT".equals(original.getSettleType())) {
            if (financeReceivableMapper.reverseReceipt(receivable.getId(), original.getAmount(),
                    AdminContext.getAdminId(), LocalDateTime.now()) == 0) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "已收金额不足，无法取消核销");
            }
        } else {
            if (financeReceivableMapper.reverseRefund(receivable.getId(), original.getAmount(),
                    AdminContext.getAdminId(), LocalDateTime.now()) == 0) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "已退金额不足，无法取消核销");
            }
        }
        FinanceSettlement reversal = new FinanceSettlement();
        reversal.setSettlementNo(financeNumberService.next("finance_settlement", "HX", LocalDateTime.now()));
        reversal.setBillId(original.getBillId());
        reversal.setReceivableId(original.getReceivableId());
        reversal.setCustomerId(original.getCustomerId());
        reversal.setSettleType(original.getSettleType());
        reversal.setAction("REVERSE");
        reversal.setAmount(original.getAmount());
        reversal.setOriginalSettlementId(original.getId());
        reversal.setBizDate(LocalDateTime.now());
        reversal.setRemark("取消核销：" + original.getSettlementNo());
        reversal.setCreatedBy(AdminContext.getAdminId());
        reversal.setCreateTime(LocalDateTime.now());
        financeSettlementMapper.insert(reversal);
    }

    private void insertSettlement(FinanceBill bill, FinanceReceivable receivable, BigDecimal amount,
                                  LocalDateTime bizDate, String remark) {
        FinanceSettlement settlement = new FinanceSettlement();
        settlement.setSettlementNo(financeNumberService.next("finance_settlement", "HX", bizDate));
        settlement.setBillId(bill.getId());
        settlement.setReceivableId(receivable.getId());
        settlement.setCustomerId(bill.getCustomerId());
        settlement.setSettleType(bill.getBillType());
        settlement.setAction("APPLY");
        settlement.setAmount(amount);
        settlement.setBizDate(bizDate);
        settlement.setRemark(remark);
        settlement.setCreatedBy(AdminContext.getAdminId());
        settlement.setCreateTime(LocalDateTime.now());
        financeSettlementMapper.insert(settlement);
    }

    private BigDecimal amount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }
}
