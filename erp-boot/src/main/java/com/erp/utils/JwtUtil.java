package com.erp.utils;

import com.erp.properties.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class JwtUtil {

    /**
     * 身份类型：后台管理员（Web 管理系统与 App 共用同一账号体系）
     */
    public static final String TYPE_ADMIN = "admin";

    /** 端标识：Web 管理系统 */
    public static final String PLATFORM_WEB = "web";
    /** 端标识：App */
    public static final String PLATFORM_APP = "app";

    private final JwtProperties jwtProperties;
    private final SecretKey secretKey;

    public JwtUtil(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
        // 启动时就把密钥建好；长度不足 32 字节 jjwt 会直接抛 WeakKeyException，避免带病启动
        this.secretKey = Keys.hmacShaKeyFor(
                jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    /** 签发管理员令牌，claims 含头像 URL、改价权限与端标识，前端解 payload 直接用 */
    public String generateAdminToken(Long adminId, String username,
                                     List<String> roles, List<String> permissions,
                                     String sid, String adminAvatar, boolean canModifyPrice,
                                     String platform){
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("id", adminId);
        extraClaims.put("username", username);
        extraClaims.put("roles", roles == null ? List.of() : roles);
        extraClaims.put("permissions", permissions == null ? List.of() : permissions);
        extraClaims.put("canModifyPrice", canModifyPrice);
        extraClaims.put("platform", platform == null ? PLATFORM_WEB : platform);
        // 个人头像 URL：顶栏头像直接解 JWT payload 用
        if (adminAvatar != null && !adminAvatar.isBlank()) {
            extraClaims.put("adminAvatar", adminAvatar);
        }
        // sid：会话标识，用于在线用户列表与退出登录时精确删除会话；老 token 没有该 claim 仍可正常鉴权
        if (sid != null && !sid.isBlank()) {
            extraClaims.put("sid", sid);
        }
        return buildToken(adminId, TYPE_ADMIN, extraClaims);
    }
    private String buildToken(Long id, String type, Map<String, Object> extraClaims) {
        return buildToken(id, type, extraClaims, jwtProperties.getExpire());
    }

    /**
     * 校验签名与有效期并解析出载荷；签名不符 / 已过期 / 格式非法都会抛 JwtException
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 真正组装、签名、生成 JWT 字符串的核心方法
     */
    private String buildToken(Long id, String type, Map<String, Object> extraClaims,
                              long expireSeconds) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(id))
                .claim("type",type)
                .claims(extraClaims)
                .issuedAt(new Date(now))
                // expire时间换算，秒换成毫秒
                .expiration(new Date(now + expireSeconds * 1000))
                // 不指定算法，jjwt按密钥长度自动选
                .signWith(secretKey)
                .compact();
    }
}
