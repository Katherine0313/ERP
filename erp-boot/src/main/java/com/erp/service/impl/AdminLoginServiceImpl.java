package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.dto.AdminLoginDTO;
import com.erp.dto.AdminRegisterDTO;
import com.erp.entity.Admin;
import com.erp.mapper.AdminMapper;
import com.erp.service.AdminLoginService;
import com.erp.utils.JwtUtil;
import com.erp.utils.PasswordUtil;
import com.erp.vo.AdminLoginVO;
import com.erp.vo.AdminUserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 登录 / 注册，Web 与 App 共用同一套账号（admin 表）。
 *
 * <p>登录流程：参数校验 → 账号定位（用户名或手机号）→ 校验密码 → 拦截停用账号 → 签发 JWT。
 */
@Service
@RequiredArgsConstructor
public class AdminLoginServiceImpl implements AdminLoginService {

    /** 11 位手机号 */
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1\\d{10}$");

    private final AdminMapper adminMapper;
    private final JwtUtil jwtUtil;

    @Override
    public AdminLoginVO login(AdminLoginDTO dto, String clientIp, String userAgent) {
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
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "账号或密码错误");
        }

        // 3. 账号停用拦截（status=0；已软删的账号查不到，走不到这里）
        if (admin.getStatus() != null && admin.getStatus() == 0) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "账号已停用");
        }

        // 4. 签发令牌并组装登录响应
        // roles / permissions 暂空（RBAC 未接入），sid 暂空（未接在线会话）
        boolean canModifyPrice = admin.getCanModifyPrice() != null && admin.getCanModifyPrice() == 1;
        String token = jwtUtil.generateAdminToken(admin.getId(), admin.getUsername(),
                List.of(), List.of(), null, admin.getAdminAvatar(), canModifyPrice, platform);
        return AdminLoginVO.builder()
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
    public void register(AdminRegisterDTO dto) {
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
        admin.setDelFlag(0);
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
