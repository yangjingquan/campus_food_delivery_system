package com.campusfood.merchant.common.utils;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** HTTP 请求认证头提取工具（供 Controller 层共用）。 */
public final class ServletAuthUtils {
    private ServletAuthUtils() {
    }

    public static String bearerToken(HttpServletRequest request) {
        return extractBearerToken(request.getHeader("Authorization"));
    }

    public static String extractBearerToken(String header) {
        if (header == null || !header.matches("Bearer [A-Za-z0-9_-]{43}")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请重新登录商户小程序");
        }
        return header.substring(7);
    }

    public static String internalApiKey(HttpServletRequest request) {
        return request.getHeader("X-Internal-Key");
    }

    /** 未配置内部密钥时关闭接口，并使用固定时间比较密钥。 */
    public static void verifyInternalKey(String configuredKey, String providedKey) {
        if (configuredKey == null || configuredKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "内部服务认证尚未配置");
        }
        if (providedKey == null || !MessageDigest.isEqual(configuredKey.getBytes(StandardCharsets.UTF_8),
                providedKey.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "内部服务认证失败");
        }
    }
}
