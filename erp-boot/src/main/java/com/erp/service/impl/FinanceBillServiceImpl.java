package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.FinanceBillAuditDTO;
import com.erp.dto.FinanceBillEntryDTO;
import com.erp.dto.FinanceBillQueryDTO;
import com.erp.dto.FinanceBillSaveDTO;
import com.erp.dto.FinancePostCmd;
import com.erp.dto.FinanceReverseCmd;
import com.erp.dto.SettlementItemDTO;
import com.erp.entity.Customer;
import com.erp.entity.FinanceAccount;
import com.erp.entity.FinanceAccountFlow;
import com.erp.entity.FinanceBill;
import com.erp.entity.FinanceBillEntry;
import com.erp.entity.FinanceInoutItem;
import com.erp.mapper.CustomerMapper;
import com.erp.mapper.FinanceAccountFlowMapper;
import com.erp.mapper.FinanceAccountMapper;
import com.erp.mapper.FinanceBillEntryMapper;
import com.erp.mapper.FinanceBillMapper;
import com.erp.mapper.FinanceInoutItemMapper;
import com.erp.mapper.FinanceSettlementMapper;
import com.erp.service.FinanceBillService;
import com.erp.service.FinanceLedgerService;
import com.erp.service.FinanceNumberService;
import com.erp.service.FinanceSettlementService;
import com.erp.vo.FinanceBillDetailVO;
import com.erp.vo.FinanceBillListVO;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class FinanceBillServiceImpl implements FinanceBillService {

    private static final Set<String> TYPES = Set.of(
            "RECEIPT", "REFUND", "TRANSFER", "OTHER_IN", "OTHER_OUT");

    @Resource
    private FinanceBillMapper financeBillMapper;
    @Resource
    private FinanceBillEntryMapper financeBillEntryMapper;
    @Resource
    private FinanceAccountFlowMapper financeAccountFlowMapper;
    @Resource
    private FinanceAccountMapper financeAccountMapper;
    @Resource
    private FinanceInoutItemMapper financeInoutItemMapper;
    @Resource
    private FinanceSettlementMapper financeSettlementMapper;
    @Resource
    private CustomerMapper customerMapper;
    @Resource
    private FinanceLedgerService financeLedgerService;
    @Resource
    private FinanceSettlementService financeSettlementService;
    @Resource
    private FinanceNumberService financeNumberService;

    @Override
    public PageResult<FinanceBillListVO> page(FinanceBillQueryDTO query) {
        FinanceBillQueryDTO q = query == null ? new FinanceBillQueryDTO() : query;
        if (q.getBillType() != null && !q.getBillType().isBlank()) {
            q.setBillType(normalizeType(q.getBillType()));
        }
        if (q.getStatus() != null && !q.getStatus().isBlank()
                && !Set.of("0", "1", "2", "3").contains(q.getStatus().trim())) {
            throw badRequest("资金单状态无效");
        }
        if (q.getBizDateStart() != null && q.getBizDateEnd() != null
                && q.getBizDateStart().isAfter(q.getBizDateEnd())) {
            throw badRequest("开始日期不能晚于结束日期");
        }
        q.setKeyword(trimToNull(q.getKeyword()));
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1 ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);
        long total = financeBillMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        return PageResult.of(total, financeBillMapper.selectPage(q, (pageNum - 1) * pageSize, pageSize));
    }

    @Override
    public FinanceBillDetailVO detail(Long id) {
        FinanceBill bill = getExisting(id);
        BigDecimal settled = money(financeSettlementMapper.sumEffectiveByBill(id));
        FinanceBillDetailVO vo = new FinanceBillDetailVO();
        vo.setBill(bill);
        vo.setEntries(financeBillEntryMapper.selectDetailByBillId(id));
        vo.setFlows(financeAccountFlowMapper.selectDetailByBillId(id));
        vo.setSettlements(financeSettlementMapper.selectByBillId(id));
        vo.setSettledAmount(settled);
        boolean canSettle = "1".equals(bill.getStatus())
                && ("RECEIPT".equals(bill.getBillType()) || "REFUND".equals(bill.getBillType()));
        vo.setUnsettledAmount(canSettle ? money(bill.getTotalAmount()).subtract(settled) : BigDecimal.ZERO);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(FinanceBillSaveDTO dto) {
        if (dto == null) {
            throw badRequest("请求体不能为空");
        }
        String requestId = required(dto.getClientRequestId(), "请求幂等键不能为空");
        FinanceBill existing = financeBillMapper.selectByClientRequestId(requestId);
        if (existing != null) {
            if ("1".equals(existing.getDeleteFlag())) {
                throw conflict("请求幂等键已属于一张已删除资金单");
            }
            return existing.getId();
        }
        LocalDateTime now = LocalDateTime.now();
        Prepared prepared = prepare(dto, now);
        FinanceBill bill = prepared.bill;
        bill.setBillNo(nextBillNo(bill.getBillType(), now));
        bill.setStatus("0");
        bill.setClientRequestId(requestId);
        bill.setCreatedBy(currentUserId());
        bill.setUpdatedBy(currentUserId());
        bill.setCreateTime(now);
        bill.setUpdateTime(now);
        try {
            financeBillMapper.insert(bill);
        } catch (DuplicateKeyException ex) {
            FinanceBill duplicated = financeBillMapper.selectByClientRequestId(requestId);
            if (duplicated != null && !"1".equals(duplicated.getDeleteFlag())) {
                return duplicated.getId();
            }
            throw conflict("资金单号、请求幂等键或来源幂等键重复");
        }
        insertEntries(bill.getId(), prepared.entries);
        return bill.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, FinanceBillSaveDTO dto) {
        FinanceBill existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿资金单可以修改");
        }
        if (dto == null) {
            throw badRequest("请求体不能为空");
        }
        LocalDateTime now = LocalDateTime.now();
        Prepared prepared = prepare(dto, now);
        if (!prepared.bill.getBillType().equals(existing.getBillType())) {
            throw badRequest("资金单类型不能修改");
        }
        FinanceBill bill = prepared.bill;
        bill.setId(id);
        bill.setUpdatedBy(currentUserId());
        bill.setUpdateTime(now);
        try {
            if (financeBillMapper.update(bill) == 0) {
                throw conflict("资金单状态已变更，请刷新后重试");
            }
        } catch (DuplicateKeyException ex) {
            throw conflict("来源幂等键已存在");
        }
        financeBillEntryMapper.markDeletedByBillId(id, newToken());
        insertEntries(id, prepared.entries);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        FinanceBill existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿资金单可以删除");
        }
        String token = newToken();
        LocalDateTime now = LocalDateTime.now();
        if (financeBillMapper.softDelete(id, token, currentUserId(), now) == 0) {
            throw conflict("资金单状态已变更，请刷新后重试");
        }
        financeBillEntryMapper.markDeletedByBillId(id, token);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, FinanceBillAuditDTO dto) {
        FinanceBill bill = getExistingForUpdate(id);
        if (!"0".equals(bill.getStatus())) {
            throw badRequest("只有草稿资金单可以审核");
        }
        List<SettlementItemDTO> settlements = dto == null ? null : dto.getSettlements();
        boolean receipt = "RECEIPT".equals(bill.getBillType());
        boolean refund = "REFUND".equals(bill.getBillType());
        if (!receipt && !refund && settlements != null && !settlements.isEmpty()) {
            throw badRequest("转账和其他收支不能核销销售应收");
        }
        if (refund && (settlements == null || settlements.isEmpty())) {
            throw badRequest("销售退款必须全部核销待退应收");
        }
        List<FinanceBillEntry> entries = financeBillEntryMapper.selectByBillId(id);
        if (entries.isEmpty()) {
            throw badRequest("账户分录不能为空");
        }
        entries.sort(Comparator.comparing(FinanceBillEntry::getAccountId)
                .thenComparing(FinanceBillEntry::getId));
        LocalDateTime now = LocalDateTime.now();
        Long operatorId = currentUserId();
        if (financeBillMapper.audit(id, operatorId, now, operatorId, now) == 0) {
            throw conflict("资金单状态已变更，请刷新后重试");
        }
        for (FinanceBillEntry entry : entries) {
            FinancePostCmd cmd = new FinancePostCmd();
            cmd.setAccountId(entry.getAccountId());
            cmd.setBillEntryId(entry.getId());
            cmd.setSourceType("FINANCE_BILL");
            cmd.setSourceId(bill.getId());
            cmd.setSourceNo(bill.getBillNo());
            cmd.setDirection(entry.getDirection());
            cmd.setAmount(entry.getAmount());
            cmd.setOccurredAt(now);
            cmd.setRemark(entry.getRemark() == null ? bill.getRemark() : entry.getRemark());
            cmd.setOperatorId(operatorId);
            financeLedgerService.post(cmd);
        }
        if ((receipt && settlements != null && !settlements.isEmpty()) || refund) {
            financeSettlementService.apply(id, settlements, bill.getBizDate(), bill.getRemark());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reverse(Long id) {
        FinanceBill bill = getExistingForUpdate(id);
        if (!"1".equals(bill.getStatus())) {
            throw badRequest("只有已审核资金单可以冲销");
        }
        if (financeSettlementMapper.countEffectiveByBill(id) > 0) {
            throw badRequest("资金单存在有效核销，请先取消核销");
        }
        List<FinanceBillEntry> entries = financeBillEntryMapper.selectByBillId(id);
        List<FinanceAccountFlow> originals = financeAccountFlowMapper.selectNormalByBillId(id);
        if (originals.size() != entries.size()) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "资金单分录与原始流水不一致，无法冲销");
        }
        LocalDateTime now = LocalDateTime.now();
        Long operatorId = currentUserId();
        if (financeBillMapper.reverse(id, operatorId, now, operatorId, now) == 0) {
            throw conflict("资金单状态已变更，请刷新后重试");
        }
        for (FinanceAccountFlow original : originals) {
            FinanceReverseCmd cmd = new FinanceReverseCmd();
            cmd.setOriginalFlowId(original.getId());
            cmd.setOccurredAt(now);
            cmd.setRemark("冲销资金单 " + bill.getBillNo());
            cmd.setOperatorId(operatorId);
            financeLedgerService.reverse(cmd);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void voidBill(Long id) {
        FinanceBill bill = getExisting(id);
        if (!"0".equals(bill.getStatus())) {
            throw badRequest("只有草稿资金单可以作废");
        }
        LocalDateTime now = LocalDateTime.now();
        if (financeBillMapper.voidBill(id, currentUserId(), now) == 0) {
            throw conflict("资金单状态已变更，请刷新后重试");
        }
    }

    private Prepared prepare(FinanceBillSaveDTO dto, LocalDateTime now) {
        if (dto.getBizDate() == null) {
            throw badRequest("业务日期不能为空");
        }
        String billType = normalizeType(dto.getBillType());
        Long customerId = dto.getCustomerId();
        Long inoutItemId = dto.getInoutItemId();
        boolean customerBill = "RECEIPT".equals(billType) || "REFUND".equals(billType);
        boolean otherBill = "OTHER_IN".equals(billType) || "OTHER_OUT".equals(billType);
        if (customerBill) {
            validateCustomer(customerId);
            if (inoutItemId != null) {
                throw badRequest("销售收退款不能选择其他收支类别");
            }
        } else {
            if (customerId != null) {
                throw badRequest("转账和其他收支不能选择客户");
            }
            if (otherBill) {
                validateInoutItem(inoutItemId, "OTHER_IN".equals(billType) ? "IN" : "OUT");
            } else if (inoutItemId != null) {
                throw badRequest("转账不能选择其他收支类别");
            }
        }

        String sourceType = trimToNull(dto.getSourceType());
        String sourceKey = trimToNull(dto.getSourceKey());
        if ((sourceType == null) != (sourceKey == null)) {
            throw badRequest("来源类型和来源幂等键必须同时填写");
        }
        List<FinanceBillEntry> entries = buildEntries(dto.getEntries(), billType);
        BigDecimal total = validateAndTotal(entries, billType);

        FinanceBill bill = new FinanceBill();
        bill.setBillType(billType);
        bill.setBizDate(dto.getBizDate());
        bill.setCustomerId(customerBill ? customerId : null);
        bill.setInoutItemId(otherBill ? inoutItemId : null);
        bill.setSourceType(sourceType == null ? null : sourceType.toUpperCase(Locale.ROOT));
        bill.setSourceId(dto.getSourceId());
        bill.setSourceKey(sourceKey);
        bill.setTotalAmount(total);
        bill.setRemark(trimToNull(dto.getRemark()));
        Prepared prepared = new Prepared();
        prepared.bill = bill;
        prepared.entries = entries;
        return prepared;
    }

    private List<FinanceBillEntry> buildEntries(List<FinanceBillEntryDTO> dtos, String billType) {
        if (dtos == null || dtos.isEmpty()) {
            throw badRequest("账户分录不能为空");
        }
        if ("TRANSFER".equals(billType) && dtos.size() != 2) {
            throw badRequest("转账必须且只能有两条账户分录");
        }
        List<FinanceBillEntry> entries = new ArrayList<>(dtos.size());
        for (FinanceBillEntryDTO dto : dtos) {
            if (dto == null || dto.getAccountId() == null) {
                throw badRequest("账户不能为空");
            }
            FinanceAccount account = financeAccountMapper.selectById(dto.getAccountId());
            if (account == null || !"1".equals(account.getStatus())) {
                throw badRequest("账户不存在、已删除或已停用：" + dto.getAccountId());
            }
            String direction = normalizeDirection(dto.getDirection());
            if (!"TRANSFER".equals(billType)) {
                String expected = "RECEIPT".equals(billType) || "OTHER_IN".equals(billType) ? "IN" : "OUT";
                if (!expected.equals(direction)) {
                    throw badRequest("资金单类型与分录方向不一致");
                }
            }
            if (dto.getAmount() == null) {
                throw badRequest("分录金额不能为空");
            }
            BigDecimal amount = dto.getAmount().setScale(2, RoundingMode.HALF_UP);
            if (amount.signum() <= 0) {
                throw badRequest("分录金额必须大于0");
            }
            FinanceBillEntry entry = new FinanceBillEntry();
            entry.setAccountId(dto.getAccountId());
            entry.setDirection(direction);
            entry.setAmount(amount);
            entry.setRemark(trimToNull(dto.getRemark()));
            entries.add(entry);
        }
        return entries;
    }

    private BigDecimal validateAndTotal(List<FinanceBillEntry> entries, String billType) {
        if (!"TRANSFER".equals(billType)) {
            return entries.stream().map(FinanceBillEntry::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        }
        FinanceBillEntry first = entries.get(0);
        FinanceBillEntry second = entries.get(1);
        if (first.getDirection().equals(second.getDirection())) {
            throw badRequest("转账必须一条转出、一条转入");
        }
        if (Objects.equals(first.getAccountId(), second.getAccountId())) {
            throw badRequest("转出账户与转入账户不能相同");
        }
        if (first.getAmount().compareTo(second.getAmount()) != 0) {
            throw badRequest("转出与转入金额必须相等");
        }
        return first.getAmount();
    }

    private void validateCustomer(Long customerId) {
        if (customerId == null) {
            throw badRequest("客户不能为空");
        }
        Customer customer = customerMapper.selectById(0L, customerId);
        if (customer == null) {
            throw badRequest("客户不存在或已删除");
        }
        if (Boolean.FALSE.equals(customer.getEnabled())) {
            throw badRequest("客户已停用");
        }
    }

    private void validateInoutItem(Long itemId, String direction) {
        if (itemId == null) {
            throw badRequest("其他收支类别不能为空");
        }
        FinanceInoutItem item = financeInoutItemMapper.selectById(itemId);
        if (item == null || !"1".equals(item.getStatus())) {
            throw badRequest("收支类别不存在、已删除或已停用");
        }
        if (!direction.equals(item.getDirection())) {
            throw badRequest("收支类别方向与资金单不一致");
        }
    }

    private void insertEntries(Long billId, List<FinanceBillEntry> entries) {
        for (FinanceBillEntry entry : entries) {
            entry.setBillId(billId);
            financeBillEntryMapper.insert(entry);
        }
    }

    private String nextBillNo(String billType, LocalDateTime now) {
        return switch (billType) {
            case "RECEIPT" -> financeNumberService.next("finance_receipt", "SK", now);
            case "REFUND" -> financeNumberService.next("finance_refund", "TK", now);
            case "TRANSFER" -> financeNumberService.next("finance_transfer", "ZZ", now);
            case "OTHER_IN" -> financeNumberService.next("finance_other_in", "SR", now);
            case "OTHER_OUT" -> financeNumberService.next("finance_other_out", "ZC", now);
            default -> throw badRequest("资金单类型无效");
        };
    }

    private FinanceBill getExisting(Long id) {
        FinanceBill bill = id == null ? null : financeBillMapper.selectById(id);
        if (bill == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "资金单不存在");
        }
        return bill;
    }

    private FinanceBill getExistingForUpdate(Long id) {
        FinanceBill bill = id == null ? null : financeBillMapper.selectByIdForUpdate(id);
        if (bill == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "资金单不存在");
        }
        return bill;
    }

    private String normalizeType(String billType) {
        if (billType == null || billType.isBlank()) {
            throw badRequest("资金单类型不能为空");
        }
        String value = billType.trim().toUpperCase(Locale.ROOT);
        if (!TYPES.contains(value)) {
            throw badRequest("资金单类型无效");
        }
        return value;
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

    private BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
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

    private Long currentUserId() {
        return AdminContext.getAdminId();
    }

    private String newToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    private BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }

    private static class Prepared {
        private FinanceBill bill;
        private List<FinanceBillEntry> entries;
    }
}
