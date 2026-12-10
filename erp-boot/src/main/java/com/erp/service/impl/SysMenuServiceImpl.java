package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.dto.SysMenuQueryDTO;
import com.erp.dto.SysMenuSaveDTO;
import com.erp.entity.SysMenu;
import com.erp.helper.PermissionHelper;
import com.erp.mapper.SysMenuMapper;
import com.erp.mapper.SysRoleMenuMapper;
import com.erp.service.SysMenuService;
import com.erp.vo.SysMenuVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 菜单管理实现：树在 Java 里组，菜单量级只有几十条。 */
@Service
public class SysMenuServiceImpl implements SysMenuService {

    /** 合法菜单类型 */
    private static final Set<String> MENU_TYPES = Set.of("M", "C", "F");

    @Resource
    private SysMenuMapper sysMenuMapper;

    @Resource
    private SysRoleMenuMapper sysRoleMenuMapper;

    @Resource
    private PermissionHelper permissionHelper;

    @Override
    public List<SysMenuVO> tree(SysMenuQueryDTO query) {
        List<SysMenuVO> flat = sysMenuMapper.selectList(query == null ? new SysMenuQueryDTO() : query);
        return buildTree(flat);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(SysMenuSaveDTO dto) {
        SysMenu menu = build(dto);
        validate(menu, null);
        Long userId = AdminContext.getAdminId();
        menu.setCreatedBy(userId);
        menu.setUpdatedBy(userId);
        menu.setCreateTime(LocalDateTime.now());
        menu.setUpdateTime(LocalDateTime.now());
        sysMenuMapper.insert(menu);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, SysMenuSaveDTO dto) {
        getExisting(id);
        SysMenu menu = build(dto);
        validate(menu, id);
        Long parentId = menu.getParentId();
        if (parentId != null && parentId.equals(id)) {
            throw badRequest("上级菜单不能是自己");
        }
        menu.setId(id);
        menu.setUpdatedBy(AdminContext.getAdminId());
        menu.setUpdateTime(LocalDateTime.now());
        if (sysMenuMapper.update(menu) == 0) {
            throw notFound();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getExisting(id);
        if (sysMenuMapper.countChildren(id) > 0) {
            throw badRequest("该菜单下还有子菜单或按钮，请先删除子节点");
        }
        if (sysRoleMenuMapper.countByMenuId(id) > 0) {
            throw badRequest("该菜单已被角色引用，请先在角色管理中取消授权");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        if (sysMenuMapper.softDelete(id, token, AdminContext.getAdminId(), LocalDateTime.now()) == 0) {
            throw notFound();
        }
    }

    @Override
    public List<SysMenuVO> currentUserMenus() {
        List<SysMenuVO> flat;
        if (permissionHelper.isSuperAdmin()) {
            // 超级管理员：不受角色菜单关联限制，直接取全部可见目录与菜单
            SysMenuQueryDTO query = new SysMenuQueryDTO();
            query.setStatus(1);
            flat = sysMenuMapper.selectList(query).stream()
                    .filter(menu -> !"F".equals(menu.getMenuType()))
                    .filter(menu -> menu.getVisible() == null || menu.getVisible() == 1)
                    .toList();
        } else {
            Long adminId = AdminContext.getAdminId();
            flat = adminId == null ? List.of() : sysMenuMapper.selectMenusByUserId(adminId);
        }
        return buildTree(flat);
    }

    private SysMenu build(SysMenuSaveDTO dto) {
        if (dto == null) {
            throw badRequest("请求体不能为空");
        }
        String name = trimToNull(dto.getMenuName());
        if (name == null) {
            throw badRequest("菜单名称不能为空");
        }
        if (name.length() > 64) {
            throw badRequest("菜单名称不能超过64个字符");
        }
        String menuType = trimToNull(dto.getMenuType());
        if (menuType == null || !MENU_TYPES.contains(menuType)) {
            throw badRequest("菜单类型只能是 M 目录 / C 菜单 / F 按钮");
        }
        String perms = trimToNull(dto.getPerms());
        if (perms != null && perms.length() > 128) {
            throw badRequest("权限串不能超过128个字符");
        }

        SysMenu menu = new SysMenu();
        menu.setParentId(dto.getParentId() == null ? 0L : dto.getParentId());
        menu.setMenuName(name);
        menu.setMenuType(menuType);
        menu.setPerms(perms);
        menu.setPath(trimToNull(dto.getPath()));
        menu.setComponent(trimToNull(dto.getComponent()));
        menu.setIcon(trimToNull(dto.getIcon()));
        menu.setSort(dto.getSort() == null ? 0 : dto.getSort());
        menu.setVisible(dto.getVisible() == null ? 1 : dto.getVisible());
        menu.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        menu.setRemark(trimToNull(dto.getRemark()));
        return menu;
    }

    private void validate(SysMenu menu, Long excludeId) {
        if (menu.getParentId() != null && menu.getParentId() != 0
                && sysMenuMapper.selectById(menu.getParentId()) == null) {
            throw badRequest("上级菜单不存在");
        }
        if (menu.getPerms() != null && sysMenuMapper.countByPerms(menu.getPerms(), excludeId) > 0) {
            throw badRequest("权限串已存在：" + menu.getPerms());
        }
    }

    /** 扁平列表组树：父节点不在结果集里的作为根 */
    private List<SysMenuVO> buildTree(List<SysMenuVO> flat) {
        Map<Long, SysMenuVO> index = new LinkedHashMap<>();
        for (SysMenuVO vo : flat) {
            vo.setChildren(new ArrayList<>());
            index.put(vo.getId(), vo);
        }
        List<SysMenuVO> roots = new ArrayList<>();
        for (SysMenuVO vo : flat) {
            SysMenuVO parent = index.get(vo.getParentId());
            if (parent != null && !parent.getId().equals(vo.getId())) {
                parent.getChildren().add(vo);
            } else {
                roots.add(vo);
            }
        }
        return roots;
    }

    private SysMenu getExisting(Long id) {
        if (id == null) {
            throw notFound();
        }
        SysMenu menu = sysMenuMapper.selectById(id);
        if (menu == null) {
            throw notFound();
        }
        return menu;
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
        return new BusinessException(HttpStatus.NOT_FOUND, "菜单不存在");
    }
}
