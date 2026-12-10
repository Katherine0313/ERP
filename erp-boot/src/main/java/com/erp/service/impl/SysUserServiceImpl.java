package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.SysUserQueryDTO;
import com.erp.dto.SysUserSaveDTO;
import com.erp.entity.Admin;
import com.erp.entity.SysRole;
import com.erp.mapper.AdminMapper;
import com.erp.mapper.SysDeptMapper;
import com.erp.mapper.SysMenuMapper;
import com.erp.mapper.SysRoleMapper;
import com.erp.mapper.SysUserRoleMapper;
import com.erp.service.SysDeptService;
import com.erp.service.SysMenuService;
import com.erp.service.SysUserService;
import com.erp.vo.CurrentUserVO;
import com.erp.vo.SysDeptVO;
import com.erp.vo.SysUserVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 用户管理实现。
 *
 * <p>admin 表同时是登录账号表，这里的增删改会直接影响登录，因此每一步都要做唯一性校验。
 */
@Service
public class SysUserServiceImpl implements SysUserService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^1\\d{10}$");

    /** 超级管理员账号 id：不允许删除、不允许停用，避免把自己锁在系统外 */
    private static final long SUPER_ADMIN_ID = 1L;

    @Resource
    private AdminMapper adminMapper;

    @Resource
    private SysDeptMapper sysDeptMapper;

    @Resource
    private SysDeptService sysDeptService;

    @Resource
    private SysRoleMapper sysRoleMapper;

    @Resource
    private SysUserRoleMapper sysUserRoleMapper;

    @Resource
    private SysMenuMapper sysMenuMapper;

    @Resource
    private SysMenuService sysMenuService;

    @Override
    public PageResult<SysUserVO> page(SysUserQueryDTO query) {
        SysUserQueryDTO q = query == null ? new SysUserQueryDTO() : query;
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1 ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }
        // 按部门筛选时，把子部门一并带上
        if (q.getDeptId() != null) {
            q.setDeptIds(sysDeptService.selfAndDescendantIds(q.getDeptId()));
            if (q.getDeptIds().isEmpty()) {
                return PageResult.of(0L, List.of());
            }
        }

        long total = adminMapper.countUserPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        List<SysUserVO> records = adminMapper.selectUserPage(q, (pageNum - 1) * pageSize, pageSize);
        return PageResult.of(total, records);
    }

    @Override
    public SysUserVO detail(Long id) {
        Admin admin = getExisting(id);
        SysUserVO vo = new SysUserVO();
        vo.setId(admin.getId());
        vo.setUsername(admin.getUsername());
        vo.setName(admin.getName());
        vo.setPhone(admin.getPhone());
        vo.setEmail(admin.getEmail());
        vo.setDeptId(admin.getDeptId());
        if (admin.getDeptId() != null) {
            SysDeptVO dept = sysDeptMapper.selectVoById(admin.getDeptId());
            vo.setDeptName(dept == null ? null : dept.getDeptName());
        }
        vo.setStatus(admin.getStatus());
        vo.setCanModifyPrice(admin.getCanModifyPrice());
        vo.setLastLoginTime(admin.getLastLoginTime());
        vo.setLastLoginIp(admin.getLastLoginIp());
        vo.setRemark(admin.getRemark());
        vo.setCreateTime(admin.getCreateTime());
        vo.setRoleIds(sysUserRoleMapper.selectRoleIdsByUserId(id));
        vo.setRoleNames(sysRoleMapper.selectRolesByUserId(id).stream().map(SysRole::getRoleName).toList());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SysUserSaveDTO dto) {
        Admin admin = build(dto);
        if (dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw badRequest("新增用户时密码不能为空");
        }
        validateUnique(admin, null);
        validateDept(admin.getDeptId());

        LocalDateTime now = LocalDateTime.now();
        admin.setPassword(dto.getPassword());
        admin.setCreateTime(now);
        admin.setUpdateTime(now);
        adminMapper.insertUser(admin);
        saveRoles(admin.getId(), dto.getRoleIds(), now);
        return admin.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, SysUserSaveDTO dto) {
        getExisting(id);
        Admin admin = build(dto);
        validateUnique(admin, id);
        validateDept(admin.getDeptId());

        LocalDateTime now = LocalDateTime.now();
        admin.setId(id);
        admin.setUpdateTime(now);
        if (adminMapper.updateUser(admin) == 0) {
            throw notFound();
        }
        // 密码非空才改
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            adminMapper.updateUserPassword(id, dto.getPassword(), now);
        }
        saveRoles(id, dto.getRoleIds(), now);
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw badRequest("状态只能是 0（停用）或 1（正常）");
        }
        getExisting(id);
        if (id == SUPER_ADMIN_ID && status == 0) {
            throw badRequest("超级管理员账号不允许停用");
        }
        if (adminMapper.updateUserStatus(id, status, LocalDateTime.now()) == 0) {
            throw notFound();
        }
    }

    @Override
    public void resetPassword(Long id, String password) {
        if (password == null || password.length() < 6 || password.length() > 20) {
            throw badRequest("密码长度需为 6-20 位");
        }
        getExisting(id);
        if (adminMapper.updateUserPassword(id, password, LocalDateTime.now()) == 0) {
            throw notFound();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getExisting(id);
        if (id == SUPER_ADMIN_ID) {
            throw badRequest("超级管理员账号不允许删除");
        }
        if (id.equals(AdminContext.getAdminId())) {
            throw badRequest("不能删除当前登录账号");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        if (adminMapper.softDeleteUser(id, token, LocalDateTime.now()) == 0) {
            throw notFound();
        }
        sysUserRoleMapper.deleteByUserId(id);
    }

    @Override
    public CurrentUserVO currentUser() {
        Long adminId = AdminContext.getAdminId();
        if (adminId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "登录已失效，请重新登录");
        }
        Admin admin = adminMapper.selectById(adminId);
        if (admin == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "账号不存在或已删除");
        }
        CurrentUserVO vo = new CurrentUserVO();
        vo.setId(admin.getId());
        vo.setUsername(admin.getUsername());
        vo.setName(admin.getName());
        vo.setPhone(admin.getPhone());
        vo.setAdminAvatar(admin.getAdminAvatar());
        vo.setDeptId(admin.getDeptId());
        if (admin.getDeptId() != null) {
            SysDeptVO dept = sysDeptMapper.selectVoById(admin.getDeptId());
            vo.setDeptName(dept == null ? null : dept.getDeptName());
        }
        vo.setCanModifyPrice(admin.getCanModifyPrice() != null && admin.getCanModifyPrice() == 1);

        // 角色与权限优先取上下文（登录时已装载），取不到再查库
        List<String> roles = AdminContext.getRoles();
        List<String> permissions = AdminContext.getPermissions();
        if (roles == null || roles.isEmpty()) {
            roles = sysRoleMapper.selectRoleCodesByUserId(adminId);
        }
        if (permissions == null || permissions.isEmpty()) {
            permissions = sysMenuMapper.selectPermsByUserId(adminId);
        }
        vo.setRoles(roles);
        vo.setPermissions(permissions);
        vo.setMenus(sysMenuService.currentUserMenus());
        return vo;
    }

    private Admin build(SysUserSaveDTO dto) {
        if (dto == null) {
            throw badRequest("请求体不能为空");
        }
        String username = trimToNull(dto.getUsername());
        if (username == null) {
            throw badRequest("登录账号不能为空");
        }
        if (username.length() > 50) {
            throw badRequest("登录账号不能超过50个字符");
        }
        String phone = trimToNull(dto.getPhone());
        if (phone != null && !PHONE_PATTERN.matcher(phone).matches()) {
            throw badRequest("请输入正确的手机号");
        }
        String email = trimToNull(dto.getEmail());
        if (email != null && email.length() > 100) {
            throw badRequest("邮箱不能超过100个字符");
        }
        String remark = trimToNull(dto.getRemark());
        if (remark != null && remark.length() > 500) {
            throw badRequest("备注不能超过500个字符");
        }

        Admin admin = new Admin();
        admin.setUsername(username);
        admin.setName(trimToNull(dto.getName()));
        admin.setPhone(phone);
        admin.setEmail(email);
        admin.setDeptId(dto.getDeptId());
        admin.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        admin.setCanModifyPrice(dto.getCanModifyPrice() == null ? 0 : dto.getCanModifyPrice());
        admin.setRemark(remark);
        return admin;
    }

    private void validateUnique(Admin admin, Long excludeId) {
        if (adminMapper.countByUsername(admin.getUsername(), excludeId) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "登录账号已存在");
        }
        if (admin.getPhone() != null && adminMapper.countByPhone(admin.getPhone(), excludeId) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "手机号已被占用");
        }
    }

    private void validateDept(Long deptId) {
        if (deptId != null && sysDeptMapper.selectById(deptId) == null) {
            throw badRequest("所属部门不存在");
        }
    }

    /** 全删全插，不做 diff：角色数量很少，简单可靠 */
    private void saveRoles(Long userId, List<Long> roleIds, LocalDateTime now) {
        sysUserRoleMapper.deleteByUserId(userId);
        if (roleIds != null && !roleIds.isEmpty()) {
            sysUserRoleMapper.batchInsert(userId, new ArrayList<>(roleIds), now);
        }
    }

    private Admin getExisting(Long id) {
        if (id == null) {
            throw notFound();
        }
        Admin admin = adminMapper.selectById(id);
        if (admin == null) {
            throw notFound();
        }
        return admin;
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
        return new BusinessException(HttpStatus.NOT_FOUND, "用户不存在");
    }
}
