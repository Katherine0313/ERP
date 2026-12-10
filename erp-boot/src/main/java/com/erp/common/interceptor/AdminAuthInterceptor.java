package com.erp.common.interceptor;

import com.erp.common.context.AdminContext;
import com.erp.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;

/**
 * 解析 Authorization: Bearer &lt;token&gt;，把管理员身份与权限放进 AdminContext。
 *
 * <p>默认只做「有 token 就解析」，不强制拦截（security.auth.required=false），
 * 与项目历史接口保持一致，避免一次性全站 401。
 * 一期系统管理的接口鉴权由 {@code @RequiresPermission} + AOP 独立完成；
 * 二期把 security.auth.required 置 true，本拦截器才会拒绝未登录请求。
 */
@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    private static final String BEARER = "Bearer ";

    /** 免登录白名单：登录、注册 */
    private static final List<String> WHITELIST = List.of(
            "/api/auth/login",
            "/api/auth/register"
    );

    @Resource
    private JwtUtil jwtUtil;

    @Value("${security.auth.required:false}")
    private boolean authRequired;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String uri = request.getRequestURI();
        boolean parsed = parseToken(request);

        // 严格模式：非白名单且未解析出身份 → 401
        if (authRequired && !parsed && !isWhitelisted(uri)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"登录已失效，请重新登录\"}");
            return false;
        }
        return true;
    }

    /** 解析 token 并写入上下文；解析成功返回 true */
    private boolean parseToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER)) {
            return false;
        }
        try {
            Claims claims = jwtUtil.parseToken(header.substring(BEARER.length()).trim());
            if (!JwtUtil.TYPE_ADMIN.equals(claims.get("type", String.class))) {
                return false;
            }
            Object rawId = claims.get("id");
            Long adminId = rawId == null ? null : Long.valueOf(rawId.toString());
            String username = claims.get("username", String.class);
            boolean canModifyPrice = Boolean.TRUE.equals(claims.get("canModifyPrice"));
            String platform = claims.get("platform", String.class);
            List<String> roles = readStringList(claims.get("roles"));
            List<String> permissions = readStringList(claims.get("permissions"));
            AdminContext.set(adminId, username, canModifyPrice, platform, roles, permissions);
            return adminId != null;
        } catch (Exception ignored) {
            // 签名不符 / 过期 / 格式非法：按匿名处理，由具体业务决定是否拒绝
            return false;
        }
    }

    private boolean isWhitelisted(String uri) {
        return WHITELIST.stream().anyMatch(uri::startsWith);
    }

    /** JWT 反序列化后是 ArrayList，统一转成 List<String> */
    @SuppressWarnings("unchecked")
    private List<String> readStringList(Object raw) {
        if (raw instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return List.of();
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        AdminContext.clear();
    }
}
