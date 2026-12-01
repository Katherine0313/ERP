package com.erp.utils;

/**
 * 密码工具。按业务要求使用明文比对，不做加密。
 */
public final class PasswordUtil {

    private PasswordUtil() {
    }

    /**
     * 校验密码：明文直接比对。
     */
    public static boolean matches(String rawPassword, String storedPassword) {
        if (rawPassword == null || storedPassword == null) {
            return false;
        }
        return rawPassword.equals(storedPassword);
    }
}
