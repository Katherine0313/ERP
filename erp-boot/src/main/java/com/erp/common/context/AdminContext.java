package com.erp.common.context;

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
        HOLDER.set(new Current(adminId, username, canModifyPrice, platform));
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

    public static void clear() {
        HOLDER.remove();
    }

    private static final class Current {
        private final Long adminId;
        private final String username;
        private final boolean canModifyPrice;
        private final String platform;

        private Current(Long adminId, String username, boolean canModifyPrice, String platform) {
            this.adminId = adminId;
            this.username = username;
            this.canModifyPrice = canModifyPrice;
            this.platform = platform;
        }
    }
}
