package com.erp.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口权限校验：当前登录用户须拥有指定权限串。
 *
 * <p>由 PermissionAspect 拦截；超级管理员（role_code = SUPER_ADMIN）直接放行。
 * 权限串格式：模块:对象:动作，例如 system:user:add。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresPermission {

    /** 权限串，如 system:user:add */
    String value();
}
