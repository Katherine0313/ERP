package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.dto.AuthLoginDTO;
import com.erp.dto.AuthRegisterDTO;
import com.erp.entity.Admin;
import com.erp.helper.PermissionHelper;
import com.erp.mapper.AdminMapper;
import com.erp.mapper.SysMenuMapper;
import com.erp.mapper.SysRoleMapper;
import com.erp.service.AuthService;
import com.erp.service.SysLogService;
import com.erp.utils.JwtUtil;
import com.erp.utils.PasswordUtil;
import com.erp.vo.AdminUserVO;
import com.erp.vo.AuthLoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 登录 / 注册，Web 与 App 共用同一套账号（admin 表）。
 *
 * <p>登录流程：参数校验 → 账号定位（用户名或手机号）→ 校验密码 → 拦截停用账号
 * → 装载角色权限 → 签发 JWT → 写登录日志。
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    /** 11 位手机号 */
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1\\d{10}$");

    private final AdminMapper adminMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysMenuMapper sysMenuMapper;
    private final SysLogService sysLogService;
    private final JwtUtil jwtUtil;

    @Override
    public AuthLoginVO login(AuthLoginDTO dto, String clientIp, String userAgent) {
        // 1. 参数校验：账号/密码都不能为空
        if (dto == null || dto.getAccount() == null || dto.getAccount().isBlank()
                || dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "账号和密码不能为空");
        }
        String platform = normalizePlatform(dto.getPlatform());
        String account = dto.getAccount().trim();

        // 2. 手机号按 phone 查，其余按 username 查；明文比对密码
        Admin admin = PHONE_PATTERN.matcher(account).matches()
                ? adminMapper.findByPhone(account)
                : adminMapper.findByUsername(account);
        // 查不到和密码错统一回同一句话，不暴露账号是否存在。
        if (admin == null || !PasswordUtil.matches(dto.getPassword(), admin.getPassword())) {
            sysLogService.recordLogin(account, null, platform, clientIp, userAgent, false, "账号或密码错误");
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "账号或密码错误");
        }

        // 3. 账号停用拦截（status=0；已软删的账号查不到，走不到这里）
        if (admin.getStatus() != null && admin.getStatus() == 0) {
            sysLogService.recordLogin(account, admin.getId(), platform, clientIp, userAgent, false, "账号已停用");
            throw new BusinessException(HttpStatus.FORBIDDEN, "账号已停用");
        }

        // 4. 装载真实角色与权限：超级管理员用通配符，避免新增菜单还要补授权
        List<String> roles = sysRoleMapper.selectRoleCodesByUserId(admin.getId());
        List<String> permissions = sysMenuMapper.selectPermsByUserId(admin.getId());
        if (roles.contains(PermissionHelper.SUPER_ADMIN)) {
            permissions = List.of(PermissionHelper.ALL_PERMS);
        }

        // 5. 签发令牌并组装登录响应
        boolean canModifyPrice = admin.getCanModifyPrice() != null && admin.getCanModifyPrice() == 1;
        String token = jwtUtil.generateAdminToken(admin.getId(), admin.getUsername(),
                roles, permissions, null, admin.getAdminAvatar(), canModifyPrice, platform);

        // 6. 登录成功：写登录日志 + 回写最后登录信息（失败不影响登录）
        sysLogService.recordLogin(admin.getUsername(), admin.getId(), platform, clientIp, userAgent, true, "登录成功");
        adminMapper.updateLastLogin(admin.getId(), LocalDateTime.now(), clientIp);

        return AuthLoginVO.builder()
                .token(token)
                .user(AdminUserVO.builder()
                        .id(admin.getId())
                        .username(admin.getUsername())
                        .name(admin.getName())
                        .phone(admin.getPhone())
                        .adminAvatar(admin.getAdminAvatar())
                        .canModifyPrice(canModifyPrice)
                        .createTime(admin.getCreateTime())
                        .build())
                .build();
    }

    @Override
    public void register(AuthRegisterDTO dto) {
        // 1. 参数校验
        if (dto == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "注册信息不能为空");
        }
        String phone = trimToNull(dto.getPhone());
        String password = dto.getPassword();
        String enterpriseName = trimToNull(dto.getEnterpriseName());
        if (phone == null || !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "请输入正确的手机号");
        }
        if (password == null || password.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "请输入登录密码");
        }
        if (password.length() < 6 || password.length() > 20) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "密码长度需为 6-20 位");
        }
        if (enterpriseName == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "请输入企业名称");
        }

        // 2. 手机号唯一：既不能重复注册，也不能和已有 username 撞车
        if (adminMapper.findByPhone(phone) != null || adminMapper.findByUsername(phone) != null) {
            throw new BusinessException(HttpStatus.CONFLICT, "该手机号已注册");
        }

        // 3. 落库：手机号同时作为登录账号，注册人为企业管理员，默认可改价
        LocalDateTime now = LocalDateTime.now();
        Admin admin = new Admin();
        admin.setUsername(phone);
        admin.setPassword(password);
        admin.setName(trimToNull(dto.getName()));
        admin.setPhone(phone);
        admin.setEnterpriseName(enterpriseName);
        admin.setStatus(1);
        admin.setCanModifyPrice(1);
        admin.setDeleteFlag("0");
        admin.setCreateTime(now);
        admin.setUpdateTime(now);
        adminMapper.insert(admin);
    }

    /** 端标识只接受 web / app，为空按 web 处理 */
    private String normalizePlatform(String platform) {
        if (platform == null || platform.isBlank()) {
            return JwtUtil.PLATFORM_WEB;
        }
        String value = platform.trim().toLowerCase();
        if (!JwtUtil.PLATFORM_WEB.equals(value) && !JwtUtil.PLATFORM_APP.equals(value)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "platform 仅支持 web 或 app");
        }
        return value;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
