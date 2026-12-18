package com.campusfood.user.common.utils;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** HTTP 请求认证头提取工具（供 Controller 层共用）。 */
public final class ServletAuthUtils {
    private ServletAuthUtils() {}

    public static String bearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ") || header.length() <= 7) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
        }
        return header.substring(7);
    }

    public static String internalApiKey(HttpServletRequest request) {
        return request.getHeader("X-Internal-Key");
    }
}
