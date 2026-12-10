package com.erp.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志：标注在 Controller 方法上，由 OperationLogAspect 自动记录。
 *
 * <p>与 jshERP 的手工埋点不同，这里是「加一行注解」，遗漏面可控。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Log {

    /** 模块名，如 用户管理 */
    String module();

    /** 操作名，如 新增用户 */
    String action();

    /** 业务类型，如 sys_user；为空则不记录 */
    String bizType() default "";

    /** 是否记录请求参数 */
    boolean saveParam() default true;
}
