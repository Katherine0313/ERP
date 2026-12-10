package com.erp.common.context;

import java.util.List;

/**
 * 当前后台管理员上下文。
 *
 * <p>由 AdminAuthInterceptor 解析 JWT 后写入，请求结束时清理。
 * 没有携带或携带非法 token 时保持为空，业务侧取到 null 即视为匿名。
 */
public final class AdminContext {

    private static final ThreadLocal<Current> HOLDER = new ThreadLocal<>();

    private AdminContext() {
    }

    public static void set(Long adminId, String username, boolean canModifyPrice, String platform) {
        set(adminId, username, canModifyPrice, platform, List.of(), List.of());
    }

    /** 带角色与权限的写入：登录后 JWT 已装载真实 RBAC 数据时使用 */
    public static void set(Long adminId, String username, boolean canModifyPrice, String platform,
                           List<String> roles, List<String> permissions) {
        HOLDER.set(new Current(adminId, username, canModifyPrice, platform, roles, permissions));
    }

    public static Long getAdminId() {
        Current current = HOLDER.get();
        return current == null ? null : current.adminId;
    }

    public static String getUsername() {
        Current current = HOLDER.get();
        return current == null ? null : current.username;
    }

    /** token 内的改价权限（可能落后于数据库，鉴权时以数据库为准） */
    public static boolean canModifyPrice() {
        Current current = HOLDER.get();
        return current != null && current.canModifyPrice;
    }

    /** token 内的端标识：web / app */
    public static String getPlatform() {
        Current current = HOLDER.get();
        return current == null ? null : current.platform;
    }

    /** token 内的角色编码集合 */
    public static List<String> getRoles() {
        Current current = HOLDER.get();
        return current == null ? List.of() : current.roles;
    }

    /** token 内的权限串集合；超级管理员为 [*:*:*] */
    public static List<String> getPermissions() {
        Current current = HOLDER.get();
        return current == null ? List.of() : current.permissions;
    }

    public static void clear() {
        HOLDER.remove();
    }

    private static final class Current {
        private final Long adminId;
        private final String username;
        private final boolean canModifyPrice;
        private final String platform;
        private final List<String> roles;
        private final List<String> permissions;

        private Current(Long adminId, String username, boolean canModifyPrice, String platform,
                        List<String> roles, List<String> permissions) {
            this.adminId = adminId;
            this.username = username;
            this.canModifyPrice = canModifyPrice;
            this.platform = platform;
            this.roles = roles == null ? List.of() : roles;
            this.permissions = permissions == null ? List.of() : permissions;
        }
    }
}
