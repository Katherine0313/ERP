package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.enums.FinanceAccountType;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.FinanceAccountQueryDTO;
import com.erp.dto.FinanceAccountSaveDTO;
import com.erp.entity.FinanceAccount;
import com.erp.mapper.FinanceAccountMapper;
import com.erp.service.FinanceAccountService;
import com.erp.vo.FinanceAccountListVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class FinanceAccountServiceImpl implements FinanceAccountService {

    @Resource
    private FinanceAccountMapper financeAccountMapper;

    @Override
    public PageResult<FinanceAccountListVO> page(FinanceAccountQueryDTO query) {
        if (query.getPageNum() == null || query.getPageNum() < 1) {
            query.setPageNum(1);
        }
        if (query.getPageSize() == null || query.getPageSize() < 1) {
            query.setPageSize(20);
        } else if (query.getPageSize() > 100) {
            query.setPageSize(100);
        }
        int offset = (query.getPageNum() - 1) * query.getPageSize();
        long total = financeAccountMapper.countPage(query);
        List<FinanceAccountListVO> records = financeAccountMapper.selectPage(query, offset, query.getPageSize());
        return PageResult.of(total, records);
    }

    @Override
    public List<FinanceAccountListVO> list(String accountType, String status) {
        return financeAccountMapper.listOptions(accountType, status);
    }

    @Override
    public FinanceAccountListVO detail(Long id) {
        FinanceAccountListVO vo = toListVO(financeAccountMapper.selectById(id));
        if (vo == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "账户不存在");
        }
        return vo;
    }

    @Override
    public Long create(FinanceAccountSaveDTO dto) {
        validate(dto);
        ensureNameUnique(dto.getAccountName().trim(), null);
        FinanceAccount account = new FinanceAccount();
        account.setAccountName(dto.getAccountName().trim());
        account.setAccountType(dto.getAccountType());
        account.setOpeningAmount(amount(dto.getOpeningAmount()));
        account.setBalance(account.getOpeningAmount());
        account.setStatus(blank(dto.getStatus()) ? "1" : dto.getStatus());
        account.setRemark(dto.getRemark());
        account.setVersion(0);
        account.setDeleteFlag("0");
        account.setDeletedToken("0");
        LocalDateTime now = LocalDateTime.now();
        Long adminId = AdminContext.getAdminId();
        account.setCreatedBy(adminId);
        account.setUpdatedBy(adminId);
        account.setCreateTime(now);
        account.setUpdateTime(now);
        financeAccountMapper.insert(account);
        return account.getId();
    }

    @Override
    public void update(Long id, FinanceAccountSaveDTO dto) {
        validate(dto);
        ensureNameUnique(dto.getAccountName().trim(), id);
        FinanceAccount old = financeAccountMapper.selectById(id);
        if (old == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "账户不存在");
        }
        boolean hasFlow = financeAccountMapper.countFlow(id) > 0;
        BigDecimal opening = amount(dto.getOpeningAmount());
        if (hasFlow) {
            if (opening.compareTo(old.getOpeningAmount()) != 0) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "账户已产生流水，期初余额不可修改");
            }
            if (!dto.getAccountType().equals(old.getAccountType())) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "账户已产生流水，账户类型不可修改");
            }
        }
        old.setAccountName(dto.getAccountName().trim());
        old.setAccountType(dto.getAccountType());
        old.setOpeningAmount(opening);
        old.setRemark(dto.getRemark());
        old.setUpdatedBy(AdminContext.getAdminId());
        old.setUpdateTime(LocalDateTime.now());
        financeAccountMapper.update(old);
    }

    @Override
    public void updateStatus(Long id, String status) {
        FinanceAccount account = financeAccountMapper.selectById(id);
        if (account == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "账户不存在");
        }
        if (!"0".equals(status) && !"1".equals(status)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "账户状态不合法");
        }
        if ("0".equals(status) && account.getBalance().compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "账户余额不为0，不能停用");
        }
        financeAccountMapper.updateStatus(id, status, AdminContext.getAdminId(), LocalDateTime.now());
    }

    @Override
    public void delete(Long id) {
        FinanceAccount account = financeAccountMapper.selectById(id);
        if (account == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "账户不存在");
        }
        if (financeAccountMapper.countFlow(id) > 0 || financeAccountMapper.countEntry(id) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "账户已被使用，不能删除");
        }
        financeAccountMapper.softDelete(id, UUID.randomUUID().toString().replace("-", ""),
                AdminContext.getAdminId(), LocalDateTime.now());
    }

    private void ensureNameUnique(String accountName, Long excludeId) {
        if (financeAccountMapper.countByName(accountName, excludeId) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "账户名称已存在");
        }
    }

    private void validate(FinanceAccountSaveDTO dto) {
        if (blank(dto.getAccountType())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "账户类型不能为空");
        }
        String accountType = dto.getAccountType().trim().toUpperCase(Locale.ROOT);
        if (!FinanceAccountType.isValid(accountType)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "账户类型不合法");
        }
        dto.setAccountType(accountType);
        if (amount(dto.getOpeningAmount()).compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "期初余额不能小于0");
        }
    }

    private BigDecimal amount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }

    private boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private FinanceAccountListVO toListVO(FinanceAccount account) {
        if (account == null) {
            return null;
        }
        FinanceAccountListVO vo = new FinanceAccountListVO();
        vo.setId(account.getId());
        vo.setAccountName(account.getAccountName());
        vo.setAccountType(account.getAccountType());
        vo.setOpeningAmount(account.getOpeningAmount());
        vo.setBalance(account.getBalance());
        vo.setStatus(account.getStatus());
        vo.setRemark(account.getRemark());
        return vo;
    }
}
