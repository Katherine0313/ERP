package com.erp.aspect;

import com.erp.annotation.Log;
import com.erp.common.context.AdminContext;
import com.erp.entity.SysOperationLog;
import com.erp.service.SysLogService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 记录 {@link Log} 标注的操作。
 *
 * <p>三个约束：异步落库（不阻塞业务）、敏感字段脱敏、超长参数截断。
 */
@Aspect
@Component
@Order(100)
public class OperationLogAspect {

    /** 参数最多保留 2000 字符 */
    private static final int MAX_PARAM_LENGTH = 2000;

    /** 需要脱敏的字段名（JSON key） */
    private static final String[] SENSITIVE_KEYS = {"password", "token", "secret", "accessKey"};

    @Resource
    private SysLogService sysLogService;

    @Resource
    private ObjectMapper objectMapper;

    @Around("@annotation(log)")
    public Object around(ProceedingJoinPoint point, Log log) throws Throwable {
        long start = System.currentTimeMillis();
        boolean success = true;
        String errorMsg = null;
        try {
            return point.proceed();
        } catch (Throwable e) {
            success = false;
            errorMsg = e.getMessage();
            throw e;
        } finally {
            try {
                SysOperationLog record = build(point, log, System.currentTimeMillis() - start, success, errorMsg);
                sysLogService.saveOperationAsync(record);
            } catch (Exception ignored) {
                // 组装日志本身出错也不能影响业务返回
            }
        }
    }

    private SysOperationLog build(ProceedingJoinPoint point, Log log, long durationMs,
                                  boolean success, String errorMsg) {
        SysOperationLog record = new SysOperationLog();
        record.setModule(log.module());
        record.setAction(log.action());
        record.setBizType(log.bizType().isEmpty() ? null : log.bizType());
        record.setDurationMs(durationMs);
        record.setStatus(success ? 0 : 1);
        record.setErrorMsg(errorMsg == null ? null : truncate(errorMsg, 1000));
        record.setOperatorId(AdminContext.getAdminId());
        record.setOperatorName(AdminContext.getUsername());
        record.setCreateTime(LocalDateTime.now());

        HttpServletRequest request = currentRequest();
        if (request != null) {
            record.setMethod(request.getMethod());
            record.setUri(truncate(request.getRequestURI(), 255));
            record.setIp(resolveIp(request));
            record.setUserAgent(truncate(request.getHeader("User-Agent"), 500));
        }
        if (log.saveParam()) {
            record.setRequestParam(buildParam(point));
        }
        return record;
    }

    /** 参数转 JSON 并脱敏；文件、流等不可序列化的直接跳过 */
    private String buildParam(ProceedingJoinPoint point) {
        try {
            List<Object> args = new ArrayList<>();
            for (Object arg : point.getArgs()) {
                if (arg instanceof MultipartFile || arg instanceof HttpServletRequest) {
                    continue;
                }
                args.add(arg);
            }
            if (args.isEmpty()) {
                return null;
            }
            String json = objectMapper.writeValueAsString(args);
            return truncate(mask(json), MAX_PARAM_LENGTH);
        } catch (Exception e) {
            return null;
        }
    }

    /** 把敏感字段的值替换成 *** */
    private String mask(String json) {
        String masked = json;
        for (String key : SENSITIVE_KEYS) {
            masked = masked.replaceAll(
                    "(\"" + key + "\"\\s*:\\s*)\"[^\"]*\"",
                    "$1\"***\"");
        }
        return masked;
    }

    private String resolveIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return truncate(forwarded.split(",")[0].trim(), 64);
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return truncate(realIp.trim(), 64);
        }
        return truncate(request.getRemoteAddr(), 64);
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
