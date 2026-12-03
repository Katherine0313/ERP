package com.erp.common.interceptor;

import com.erp.common.context.AdminContext;
import com.erp.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 解析 Authorization: Bearer &lt;token&gt;，把管理员身份放进 AdminContext。
 *
 * <p>这里只做「有 token 就解析」，不强制拦截：项目历史接口没有鉴权，
 * 直接拒绝会让所有未登录调用 401。后续要收紧时，把 return true 改成 401 即可。
 */
@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    private static final String BEARER = "Bearer ";

    @Resource
    private JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER)) {
            return true;
        }
        try {
            Claims claims = jwtUtil.parseToken(header.substring(BEARER.length()).trim());
            if (!JwtUtil.TYPE_ADMIN.equals(claims.get("type", String.class))) {
                return true;
            }
            Object rawId = claims.get("id");
            Long adminId = rawId == null ? null : Long.valueOf(rawId.toString());
            String username = claims.get("username", String.class);
            boolean canModifyPrice = Boolean.TRUE.equals(claims.get("canModifyPrice"));
            String platform = claims.get("platform", String.class);
            AdminContext.set(adminId, username, canModifyPrice, platform);
        } catch (Exception ignored) {
            // 签名不符 / 过期 / 格式非法：按匿名处理，由具体业务决定是否拒绝
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        AdminContext.clear();
    }
}
