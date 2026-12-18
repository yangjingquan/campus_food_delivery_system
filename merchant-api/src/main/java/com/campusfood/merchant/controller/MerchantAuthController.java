package com.campusfood.merchant.controller;

import com.campusfood.merchant.common.utils.ServletAuthUtils;
import com.campusfood.merchant.service.ISessionService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 商户登录与登出控制器。 */
@RestController
@RequestMapping("/api/merchant/v1")
public class MerchantAuthController {
    private final ISessionService sessions;

    public MerchantAuthController(ISessionService sessions) {
        this.sessions = sessions;
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody Map<String, Object> body) {
        return sessions.login(body);
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        sessions.logout(ServletAuthUtils.bearerToken(request));
        return ResponseEntity.noContent().build();
    }
}
