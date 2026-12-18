package com.campusfood.user.controller;

import com.campusfood.user.common.utils.ServletAuthUtils;
import com.campusfood.user.service.IAuthService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 用户登录与登出控制器。 */
@RestController
@RequestMapping("/api/user/v1")
public class UserAuthController {
    private final IAuthService authService;

    public UserAuthController(IAuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/wechat")
    public Map<String, Object> login(@RequestBody Map<String, Object> body) {
        return authService.login(String.valueOf(body.getOrDefault("code", "")));
    }

    @PostMapping("/auth/logout")
    public Map<String, Object> logout(HttpServletRequest request) {
        authService.logout(ServletAuthUtils.bearerToken(request));
        return Map.of("ok", true);
    }
}
