package com.erp.helper;

import com.erp.common.context.AdminContext;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 当前用户的权限判断。
 *
 * <p>权限数据来自 JWT（登录时装载），因此改角色后需重新登录才生效；
 * 二期改为 Redis 缓存 + 主动失效。
 */
@Component
public class PermissionHelper {

    /** 超级管理员角色编码 */
    public static final String SUPER_ADMIN = "SUPER_ADMIN";

    /** 通配权限串 */
    public static final String ALL_PERMS = "*:*:*";

    /** 是否超级管理员 */
    public boolean isSuperAdmin() {
        List<String> roles = AdminContext.getRoles();
        return roles != null && roles.contains(SUPER_ADMIN);
    }

    /** 是否拥有指定权限串；超管或通配一律放行 */
    public boolean hasPermission(String permission) {
        if (permission == null || permission.isBlank()) {
            return true;
        }
        List<String> permissions = AdminContext.getPermissions();
        if (permissions == null || permissions.isEmpty()) {
            return false;
        }
        return permissions.contains(ALL_PERMS) || permissions.contains(permission);
    }

    /** 前端按钮指令用：返回当前用户的全部权限串 */
    public List<String> currentPermissions() {
        return AdminContext.getPermissions();
    }
}
