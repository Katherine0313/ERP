package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.FinanceFlowQueryDTO;
import com.erp.dto.FinancePostCmd;
import com.erp.dto.FinanceReverseCmd;
import com.erp.entity.FinanceAccount;
import com.erp.entity.FinanceAccountFlow;
import com.erp.mapper.FinanceAccountFlowMapper;
import com.erp.mapper.FinanceAccountMapper;
import com.erp.service.FinanceLedgerService;
import com.erp.vo.FinanceAccountFlowVO;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class FinanceLedgerServiceImpl implements FinanceLedgerService {

    @Resource
    private FinanceAccountMapper financeAccountMapper;
    @Resource
    private FinanceAccountFlowMapper financeAccountFlowMapper;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public FinanceAccountFlow post(FinancePostCmd cmd) {
        if (cmd == null) {
            throw badRequest("过账命令不能为空");
        }
        String direction = normalizeDirection(cmd.getDirection());
        BigDecimal amount = positiveAmount(cmd.getAmount());
        FinanceAccountFlow flow = new FinanceAccountFlow();
        flow.setAccountId(cmd.getAccountId());
        flow.setBillEntryId(cmd.getBillEntryId());
        flow.setSourceType(required(cmd.getSourceType(), "来源类型不能为空").toUpperCase(Locale.ROOT));
        if (cmd.getSourceId() == null) {
            throw badRequest("来源ID不能为空");
        }
        flow.setSourceId(cmd.getSourceId());
        flow.setSourceNo(required(cmd.getSourceNo(), "来源单号不能为空"));
        flow.setDirection(direction);
        flow.setAmount(amount);
        flow.setFlowKind("NORMAL");
        flow.setOccurredAt(cmd.getOccurredAt() == null ? LocalDateTime.now() : cmd.getOccurredAt());
        flow.setRemark(trimToNull(cmd.getRemark()));
        flow.setCreatedBy(cmd.getOperatorId());
        return apply(flow, null);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public FinanceAccountFlow reverse(FinanceReverseCmd cmd) {
        if (cmd == null || cmd.getOriginalFlowId() == null) {
            throw badRequest("原流水不能为空");
        }
        FinanceAccountFlow original = financeAccountFlowMapper.selectById(cmd.getOriginalFlowId());
        if (original == null) {
            throw badRequest("原资金流水不存在");
        }
        if (!"NORMAL".equals(original.getFlowKind())) {
            throw badRequest("反向流水不能再次冲销");
        }
        if (financeAccountFlowMapper.selectByReversedFlowId(original.getId()) != null) {
            throw conflict("原资金流水已冲销");
        }

        FinanceAccountFlow reverse = new FinanceAccountFlow();
        reverse.setAccountId(original.getAccountId());
        reverse.setBillEntryId(original.getBillEntryId());
        reverse.setSourceType(original.getSourceType());
        reverse.setSourceId(original.getSourceId());
        reverse.setSourceNo(original.getSourceNo());
        reverse.setDirection("IN".equals(original.getDirection()) ? "OUT" : "IN");
        reverse.setAmount(original.getAmount());
        reverse.setFlowKind("REVERSE");
        reverse.setOccurredAt(cmd.getOccurredAt() == null ? LocalDateTime.now() : cmd.getOccurredAt());
        reverse.setRemark(trimToNull(cmd.getRemark()) == null
                ? "冲销流水#" + original.getId() : trimToNull(cmd.getRemark()));
        reverse.setCreatedBy(cmd.getOperatorId());
        return apply(reverse, original.getId());
    }

    private FinanceAccountFlow apply(FinanceAccountFlow flow, Long reversedFlowId) {
        if (flow.getAccountId() == null) {
            throw badRequest("账户不能为空");
        }
        FinanceAccount account = financeAccountMapper.selectByIdForUpdate(flow.getAccountId());
        if (account == null) {
            throw badRequest("账户不存在或已删除");
        }
        if (!"1".equals(account.getStatus())) {
            throw badRequest("账户已停用：" + account.getAccountName());
        }
        BigDecimal before = money(account.getBalance());
        BigDecimal after = "IN".equals(flow.getDirection())
                ? before.add(flow.getAmount()) : before.subtract(flow.getAmount());
        if (after.signum() < 0) {
            throw badRequest("账户余额不足：" + account.getAccountName());
        }
        int changed = financeAccountMapper.changeBalance(account.getId(), flow.getDirection(),
                flow.getAmount(), flow.getCreatedBy(), LocalDateTime.now());
        if (changed == 0) {
            throw conflict("账户状态或余额已变更，请刷新后重试");
        }

        flow.setBalanceBefore(before);
        flow.setBalanceAfter(after);
        flow.setReversedFlowId(reversedFlowId);
        flow.setCreateTime(LocalDateTime.now());
        try {
            financeAccountFlowMapper.insert(flow);
        } catch (DuplicateKeyException ex) {
            throw conflict("REVERSE".equals(flow.getFlowKind()) ? "原资金流水已冲销" : "该分录已生成资金流水");
        }
        return flow;
    }

    @Override
    public PageResult<FinanceAccountFlowVO> page(FinanceFlowQueryDTO query) {
        FinanceFlowQueryDTO q = query == null ? new FinanceFlowQueryDTO() : query;
        if (q.getOccurredStart() != null && q.getOccurredEnd() != null
                && q.getOccurredStart().isAfter(q.getOccurredEnd())) {
            throw badRequest("开始时间不能晚于结束时间");
        }
        if (q.getDirection() != null && !q.getDirection().isBlank()) {
            q.setDirection(normalizeDirection(q.getDirection()));
        }
        if (q.getFlowKind() != null && !q.getFlowKind().isBlank()) {
            String kind = q.getFlowKind().trim().toUpperCase(Locale.ROOT);
            if (!"NORMAL".equals(kind) && !"REVERSE".equals(kind)) {
                throw badRequest("流水类型只能是 NORMAL / REVERSE");
            }
            q.setFlowKind(kind);
        }
        if (q.getSourceType() != null && !q.getSourceType().isBlank()) {
            q.setSourceType(q.getSourceType().trim().toUpperCase(Locale.ROOT));
        }
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1 ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);
        long total = financeAccountFlowMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        return PageResult.of(total, financeAccountFlowMapper.selectPage(
                q, (pageNum - 1) * pageSize, pageSize));
    }

    private BigDecimal positiveAmount(BigDecimal value) {
        if (value == null) {
            throw badRequest("过账金额不能为空");
        }
        BigDecimal amount = value.setScale(2, RoundingMode.HALF_UP);
        if (amount.signum() <= 0) {
            throw badRequest("过账金额必须大于0");
        }
        return amount;
    }

    private BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    private String normalizeDirection(String direction) {
        if (direction == null || direction.isBlank()) {
            throw badRequest("收支方向不能为空");
        }
        String value = direction.trim().toUpperCase(Locale.ROOT);
        if (!"IN".equals(value) && !"OUT".equals(value)) {
            throw badRequest("收支方向只能是 IN / OUT");
        }
        return value;
    }

    private String required(String value, String message) {
        String result = trimToNull(value);
        if (result == null) {
            throw badRequest(message);
        }
        return result;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    private BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }
}
