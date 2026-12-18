package com.campusfood.admin.controller;

import com.campusfood.admin.domain.dto.AdminActionRequest;
import com.campusfood.admin.service.IAdminService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 管理员运营概览、工作台及通用业务动作控制器。 */
@RestController
@RequestMapping("/api/admin/v1")
public class AdminDashboardController {
    private final IAdminService service;

    public AdminDashboardController(IAdminService service) {
        this.service = service;
    }

    @GetMapping("/workspace")
    public Map<String, Object> workspace(@RequestParam String section,
                                         @RequestHeader(value = "Authorization", required = false) String authorization) {
        return service.workspace(section, authorization);
    }

    @GetMapping("/overview")
    public Map<String, Object> overview(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return service.overview(authorization);
    }

    @PostMapping("/actions")
    public Map<String, Object> action(@RequestBody AdminActionRequest body,
                                      @RequestHeader(value = "Authorization", required = false) String authorization) {
        return service.action(body, authorization);
    }
}
