package com.campusfood.rider.common.utils;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** HTTP 请求认证头提取工具（供 Controller 层共用）。 */
public final class ServletAuthUtils {
    private ServletAuthUtils() {
    }

    public static String bearerToken(HttpServletRequest request) {
        return bearerToken(request == null ? null : request.getHeader(HttpHeaders.AUTHORIZATION));
    }

    public static String bearerToken(String authorization) {
        if (authorization == null || !authorization.matches("Bearer [A-Za-z0-9_-]{43}")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请重新进行微信登录");
        }
        return authorization.substring(7);
    }
}
