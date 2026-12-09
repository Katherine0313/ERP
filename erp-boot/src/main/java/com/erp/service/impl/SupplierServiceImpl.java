package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.SupplierQueryDTO;
import com.erp.dto.SupplierSaveDTO;
import com.erp.entity.Supplier;
import com.erp.mapper.SupplierMapper;
import com.erp.service.SupplierService;
import com.erp.vo.SupplierVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class SupplierServiceImpl implements SupplierService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    @Resource
    private SupplierMapper supplierMapper;

    @Override
    public PageResult<SupplierVO> page(SupplierQueryDTO query) {
        SupplierQueryDTO q = normalize(query);
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1 ? 20 : Math.min(q.getPageSize(), 100);
        long total = supplierMapper.countPage(currentTenantId(), q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        List<SupplierVO> records = supplierMapper.selectPage(
                currentTenantId(), q, (pageNum - 1) * pageSize, pageSize);
        return PageResult.of(total, records);
    }

    @Override
    public List<SupplierVO> listOptions(String keyword) {
        return supplierMapper.selectOptions(currentTenantId(), trimToNull(keyword));
    }

    @Override
    public Supplier detail(Long id) {
        Supplier supplier = supplierMapper.selectById(currentTenantId(), id);
        if (supplier == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "供应商不存在或已删除");
        }
        return supplier;
    }

    @Override
    public Supplier getEnabled(Long id) {
        if (id == null) {
            throw badRequest("供应商不能为空");
        }
        Supplier supplier = detail(id);
        if (Boolean.FALSE.equals(supplier.getEnabled())) {
            throw badRequest("供应商已停用：" + supplier.getName());
        }
        return supplier;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SupplierSaveDTO dto) {
        String name = trimToNull(dto.getName());
        if (name == null) {
            throw badRequest("供应商名称不能为空");
        }
        if (supplierMapper.countByName(currentTenantId(), name, null) > 0) {
            throw badRequest("供应商名称已存在：" + name);
        }
        Integer sort = resolveSort(dto.getSort(), null);
        LocalDateTime now = LocalDateTime.now();
        Long adminId = currentUserId();

        Supplier supplier = new Supplier();
        supplier.setTenantId(currentTenantId());
        supplier.setName(name);
        supplier.setSupplierType(defaultIfBlank(dto.getSupplierType(), "1"));
        supplier.setSupplierCategory(defaultIfBlank(dto.getSupplierCategory(), "GOODS"));
        supplier.setContacts(trimToNull(dto.getContacts()));
        supplier.setMobile(trimToNull(dto.getMobile()));
        supplier.setPhone(trimToNull(dto.getPhone()));
        supplier.setFax(trimToNull(dto.getFax()));
        supplier.setEmail(trimToNull(dto.getEmail()));
        supplier.setTaxNum(trimToNull(dto.getTaxNum()));
        supplier.setTaxRate(dto.getTaxRate() == null ? ZERO : dto.getTaxRate());
        supplier.setBankName(trimToNull(dto.getBankName()));
        supplier.setAccountNumber(trimToNull(dto.getAccountNumber()));
        supplier.setAddress(trimToNull(dto.getAddress()));
        supplier.setPostCode(trimToNull(dto.getPostCode()));
        supplier.setBeginNeedPay(dto.getBeginNeedPay() == null ? ZERO : dto.getBeginNeedPay());
        supplier.setSort(sort);
        supplier.setEnabled(dto.getEnabled() == null || dto.getEnabled());
        supplier.setRemark(trimToNull(dto.getRemark()));
        supplier.setCreatedBy(adminId);
        supplier.setUpdatedBy(adminId);
        supplier.setCreateTime(now);
        supplier.setUpdateTime(now);
        supplierMapper.insert(supplier);
        generateSupplierNoIfAbsent(supplier);
        return supplier.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, SupplierSaveDTO dto) {
        Supplier existing = detail(id);
        String name = trimToNull(dto.getName());
        if (name == null) {
            throw badRequest("供应商名称不能为空");
        }
        if (supplierMapper.countByName(currentTenantId(), name, id) > 0) {
            throw badRequest("供应商名称已存在：" + name);
        }
        Integer sort = resolveSort(dto.getSort(), id);

        Supplier supplier = new Supplier();
        supplier.setId(existing.getId());
        supplier.setTenantId(currentTenantId());
        supplier.setSupplierNo(existing.getSupplierNo());
        supplier.setName(name);
        supplier.setSupplierType(defaultIfBlank(dto.getSupplierType(), "1"));
        supplier.setSupplierCategory(defaultIfBlank(dto.getSupplierCategory(), "GOODS"));
        supplier.setContacts(trimToNull(dto.getContacts()));
        supplier.setMobile(trimToNull(dto.getMobile()));
        supplier.setPhone(trimToNull(dto.getPhone()));
        supplier.setFax(trimToNull(dto.getFax()));
        supplier.setEmail(trimToNull(dto.getEmail()));
        supplier.setTaxNum(trimToNull(dto.getTaxNum()));
        supplier.setTaxRate(dto.getTaxRate() == null ? ZERO : dto.getTaxRate());
        supplier.setBankName(trimToNull(dto.getBankName()));
        supplier.setAccountNumber(trimToNull(dto.getAccountNumber()));
        supplier.setAddress(trimToNull(dto.getAddress()));
        supplier.setPostCode(trimToNull(dto.getPostCode()));
        // 期初应付只在新建时写入，更新不覆盖
        supplier.setSort(sort);
        supplier.setEnabled(dto.getEnabled() == null ? existing.getEnabled() : dto.getEnabled());
        supplier.setRemark(trimToNull(dto.getRemark()));
        supplier.setUpdatedBy(currentUserId());
        supplier.setUpdateTime(LocalDateTime.now());
        if (supplierMapper.update(supplier) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "供应商状态已变更，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Boolean enabled) {
        if (enabled == null) {
            throw badRequest("启用状态不能为空");
        }
        Supplier existing = detail(id);
        if (supplierMapper.updateEnabled(currentTenantId(), existing.getId(), enabled,
                currentUserId(), LocalDateTime.now()) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "供应商状态已变更，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Supplier existing = detail(id);
        if (supplierMapper.countReferenced(existing.getId()) > 0) {
            throw badRequest("供应商已被采购单据引用，不能删除，请改为停用");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        if (supplierMapper.softDelete(currentTenantId(), existing.getId(), token,
                currentUserId(), LocalDateTime.now()) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "供应商状态已变更，请刷新后重试");
        }
    }

    private Integer resolveSort(Integer sort, Long excludeId) {
        if (sort == null) {
            return supplierMapper.selectMaxSort(currentTenantId()) + 1;
        }
        if (supplierMapper.countBySort(currentTenantId(), sort, excludeId) > 0) {
            throw badRequest("排序值已存在，请换一个");
        }
        return sort;
    }

    private void generateSupplierNoIfAbsent(Supplier supplier) {
        if (supplier.getSupplierNo() != null) {
            return;
        }
        String supplierNo = String.format("SP%06d", supplier.getId());
        if (supplierMapper.updateSupplierNo(supplier.getTenantId(), supplier.getId(), supplierNo) != 1) {
            throw new IllegalStateException("生成供应商编号失败");
        }
        supplier.setSupplierNo(supplierNo);
    }

    private SupplierQueryDTO normalize(SupplierQueryDTO query) {
        SupplierQueryDTO q = query == null ? new SupplierQueryDTO() : query;
        q.setKeyword(trimToNull(q.getKeyword()));
        q.setSupplierType(trimToNull(q.getSupplierType()));
        q.setSupplierCategory(trimToNull(q.getSupplierCategory()));
        return q;
    }

    private String defaultIfBlank(String value, String defaultValue) {
        String trimmed = trimToNull(value);
        return trimmed == null ? defaultValue : trimmed;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Long currentTenantId() {
        return 0L;
    }

    private Long currentUserId() {
        return AdminContext.getAdminId();
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }
}
