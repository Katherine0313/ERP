package com.erp.aspect;

import com.erp.annotation.RequiresPermission;
import com.erp.common.exception.BusinessException;
import com.erp.helper.PermissionHelper;
import jakarta.annotation.Resource;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * 校验 {@link RequiresPermission}：超级管理员直接放行，其余按权限串匹配。
 *
 * <p>这是「功能权限」的唯一服务端边界，前端 v-perm 只做按钮隐藏。
 */
@Aspect
@Component
public class PermissionAspect {

    @Resource
    private PermissionHelper permissionHelper;

    @Before("@annotation(requiresPermission)")
    public void check(JoinPoint point, RequiresPermission requiresPermission) {
        if (permissionHelper.isSuperAdmin()) {
            return;
        }
        if (!permissionHelper.hasPermission(requiresPermission.value())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "无权限操作：" + requiresPermission.value());
        }
    }
}
