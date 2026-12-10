package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.SysMenuQueryDTO;
import com.erp.dto.SysRoleQueryDTO;
import com.erp.dto.SysRoleSaveDTO;
import com.erp.entity.SysRole;
import com.erp.mapper.SysRoleMapper;
import com.erp.mapper.SysRoleMenuMapper;
import com.erp.mapper.SysUserRoleMapper;
import com.erp.service.SysMenuService;
import com.erp.service.SysRoleService;
import com.erp.vo.SysRoleMenuVO;
import com.erp.vo.SysRoleVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** 角色管理实现。 */
@Service
public class SysRoleServiceImpl implements SysRoleService {

    /** 超级管理员角色 id：不可删除、不可改编码 */
    private static final long SUPER_ADMIN_ROLE_ID = 1L;

    private static final String SUPER_ADMIN_CODE = "SUPER_ADMIN";

    /** 合法数据范围 */
    private static final Set<Integer> DATA_SCOPES = Set.of(1, 2, 3, 4);

    /** 合法价格屏蔽项 */
    private static final Set<String> PRICE_SCOPES = Set.of("PURCHASE", "SALE", "RETAIL", "COST");

    @Resource
    private SysRoleMapper sysRoleMapper;

    @Resource
    private SysRoleMenuMapper sysRoleMenuMapper;

    @Resource
    private SysUserRoleMapper sysUserRoleMapper;

    @Resource
    private SysMenuService sysMenuService;

    @Override
    public PageResult<SysRoleVO> page(SysRoleQueryDTO query) {
        SysRoleQueryDTO q = query == null ? new SysRoleQueryDTO() : query;
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1 ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }
        long total = sysRoleMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        return PageResult.of(total, sysRoleMapper.selectPage(q, (pageNum - 1) * pageSize, pageSize));
    }

    @Override
    public List<SysRoleVO> listOptions() {
        return sysRoleMapper.selectOptions();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(SysRoleSaveDTO dto) {
        SysRole role = build(dto);
        if (sysRoleMapper.countByCode(role.getRoleCode(), null) > 0) {
            throw badRequest("角色编码已存在");
        }
        Long userId = AdminContext.getAdminId();
        role.setCreatedBy(userId);
        role.setUpdatedBy(userId);
        role.setCreateTime(LocalDateTime.now());
        role.setUpdateTime(LocalDateTime.now());
        sysRoleMapper.insert(role);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, SysRoleSaveDTO dto) {
        SysRole existing = getExisting(id);
        SysRole role = build(dto);
        if (id == SUPER_ADMIN_ROLE_ID && !SUPER_ADMIN_CODE.equals(role.getRoleCode())) {
            throw badRequest("超级管理员角色编码不允许修改");
        }
        if (sysRoleMapper.countByCode(role.getRoleCode(), id) > 0) {
            throw badRequest("角色编码已存在");
        }
        role.setId(id);
        role.setUpdatedBy(AdminContext.getAdminId());
        role.setUpdateTime(LocalDateTime.now());
        if (sysRoleMapper.update(role) == 0) {
            throw notFound();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getExisting(id);
        if (id == SUPER_ADMIN_ROLE_ID) {
            throw badRequest("超级管理员角色不允许删除");
        }
        long userCount = sysUserRoleMapper.countByRoleId(id);
        if (userCount > 0) {
            throw badRequest("该角色下还有 " + userCount + " 个用户，请先调整用户角色");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        if (sysRoleMapper.softDelete(id, token, AdminContext.getAdminId(), LocalDateTime.now()) == 0) {
            throw notFound();
        }
        sysRoleMenuMapper.deleteByRoleId(id);
    }

    @Override
    public SysRoleMenuVO menuTree(Long roleId) {
        getExisting(roleId);
        SysRoleMenuVO vo = new SysRoleMenuVO();
        vo.setMenus(sysMenuService.tree(new SysMenuQueryDTO()));
        vo.setCheckedIds(sysRoleMenuMapper.selectMenuIdsByRoleId(roleId));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveMenus(Long roleId, List<Long> menuIds) {
        getExisting(roleId);
        sysRoleMenuMapper.deleteByRoleId(roleId);
        if (menuIds != null && !menuIds.isEmpty()) {
            sysRoleMenuMapper.batchInsert(roleId, new ArrayList<>(menuIds), LocalDateTime.now());
        }
    }

    private SysRole build(SysRoleSaveDTO dto) {
        if (dto == null) {
            throw badRequest("请求体不能为空");
        }
        String code = trimToNull(dto.getRoleCode());
        if (code == null) {
            throw badRequest("角色编码不能为空");
        }
        if (code.length() > 64) {
            throw badRequest("角色编码不能超过64个字符");
        }
        String name = trimToNull(dto.getRoleName());
        if (name == null) {
            throw badRequest("角色名称不能为空");
        }
        if (name.length() > 64) {
            throw badRequest("角色名称不能超过64个字符");
        }
        int dataScope = dto.getDataScope() == null ? 4 : dto.getDataScope();
        if (!DATA_SCOPES.contains(dataScope)) {
            throw badRequest("数据范围只能是 1 本人 / 2 本部门 / 3 本部门及下级 / 4 全部");
        }
        String priceScope = normalizePriceScope(dto.getPriceScope());

        SysRole role = new SysRole();
        role.setRoleCode(code);
        role.setRoleName(name);
        role.setDataScope(dataScope);
        role.setPriceScope(priceScope);
        role.setSort(dto.getSort() == null ? 0 : dto.getSort());
        role.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        role.setRemark(trimToNull(dto.getRemark()));
        return role;
    }

    /** 价格屏蔽项去重、去空、按白名单校验 */
    private String normalizePriceScope(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        List<String> normalized = new ArrayList<>();
        for (String item : raw.split(",")) {
            String value = item.trim().toUpperCase();
            if (value.isEmpty()) {
                continue;
            }
            if (!PRICE_SCOPES.contains(value)) {
                throw badRequest("价格屏蔽项不支持：" + value);
            }
            if (!normalized.contains(value)) {
                normalized.add(value);
            }
        }
        return String.join(",", normalized);
    }

    private SysRole getExisting(Long id) {
        if (id == null) {
            throw notFound();
        }
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null) {
            throw notFound();
        }
        return role;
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
        return new BusinessException(HttpStatus.NOT_FOUND, "角色不存在");
    }
}
