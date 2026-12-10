package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.SysTenantQueryDTO;
import com.erp.dto.SysTenantSaveDTO;
import com.erp.entity.SysTenant;
import com.erp.mapper.SysTenantMapper;
import com.erp.service.SysTenantService;
import com.erp.vo.SysTenantVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** 租户管理实现。 */
@Service
public class SysTenantServiceImpl implements SysTenantService {

    @Resource
    private SysTenantMapper sysTenantMapper;

    @Override
    public PageResult<SysTenantVO> page(SysTenantQueryDTO query) {
        SysTenantQueryDTO q = query == null ? new SysTenantQueryDTO() : query;
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1 ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }
        long total = sysTenantMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        return PageResult.of(total, sysTenantMapper.selectPage(q, (pageNum - 1) * pageSize, pageSize));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(SysTenantSaveDTO dto) {
        SysTenant tenant = build(dto);
        if (sysTenantMapper.countByCode(tenant.getTenantCode(), null) > 0) {
            throw badRequest("租户编码已存在");
        }
        Long userId = AdminContext.getAdminId();
        tenant.setCreatedBy(userId);
        tenant.setUpdatedBy(userId);
        tenant.setCreateTime(LocalDateTime.now());
        tenant.setUpdateTime(LocalDateTime.now());
        sysTenantMapper.insert(tenant);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, SysTenantSaveDTO dto) {
        if (sysTenantMapper.selectById(id) == null) {
            throw notFound();
        }
        SysTenant tenant = build(dto);
        if (sysTenantMapper.countByCode(tenant.getTenantCode(), id) > 0) {
            throw badRequest("租户编码已存在");
        }
        tenant.setId(id);
        tenant.setUpdatedBy(AdminContext.getAdminId());
        tenant.setUpdateTime(LocalDateTime.now());
        if (sysTenantMapper.update(tenant) == 0) {
            throw notFound();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (sysTenantMapper.selectById(id) == null) {
            throw notFound();
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        if (sysTenantMapper.softDelete(id, token, AdminContext.getAdminId(), LocalDateTime.now()) == 0) {
            throw notFound();
        }
    }

    private SysTenant build(SysTenantSaveDTO dto) {
        if (dto == null) {
            throw badRequest("请求体不能为空");
        }
        String code = trimToNull(dto.getTenantCode());
        if (code == null) {
            throw badRequest("租户编码不能为空");
        }
        String name = trimToNull(dto.getTenantName());
        if (name == null) {
            throw badRequest("租户名称不能为空");
        }
        SysTenant tenant = new SysTenant();
        tenant.setTenantCode(code);
        tenant.setTenantName(name);
        tenant.setContactName(trimToNull(dto.getContactName()));
        tenant.setContactPhone(trimToNull(dto.getContactPhone()));
        tenant.setUserLimit(dto.getUserLimit() == null ? 0 : dto.getUserLimit());
        tenant.setExpireTime(dto.getExpireTime());
        tenant.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        tenant.setRemark(trimToNull(dto.getRemark()));
        return tenant;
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

    private BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "租户不存在");
    }
}
