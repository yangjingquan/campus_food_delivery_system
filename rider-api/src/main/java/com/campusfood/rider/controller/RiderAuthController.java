package com.campusfood.rider.controller;

import com.campusfood.rider.common.utils.ServletAuthUtils;
import com.campusfood.rider.domain.dto.LoginRequest;
import com.campusfood.rider.service.IRiderIdentityService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 骑手登录与登出控制器。 */
@RestController
@RequestMapping("/api/rider/v1")
public class RiderAuthController {
    private final IRiderIdentityService identities;

    public RiderAuthController(IRiderIdentityService identities) {
        this.identities = identities;
    }

    @PostMapping("/auth/login")
    public Object login(@RequestBody LoginRequest body) {
        return identities.login(body.code());
    }

    @PostMapping("/auth/logout")
    public Map<String, Boolean> logout(HttpServletRequest request) {
        identities.logout(ServletAuthUtils.bearerToken(request));
        return Map.of("ok", true);
    }
}
