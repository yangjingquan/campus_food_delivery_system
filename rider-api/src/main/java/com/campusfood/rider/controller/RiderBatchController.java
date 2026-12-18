package com.campusfood.rider.controller;

import com.campusfood.rider.common.utils.ServletAuthUtils;
import com.campusfood.rider.service.IRiderIdentityService;
import com.campusfood.rider.service.IRiderOrderService;
import com.campusfood.rider.service.IRiderReminderService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 骑手待领餐批次与提醒订阅控制器。 */
@RestController
@RequestMapping("/api/rider/v1")
public class RiderBatchController {
    private final IRiderIdentityService identities;
    private final IRiderOrderService orders;
    private final IRiderReminderService reminders;

    public RiderBatchController(IRiderIdentityService identities,
                                IRiderOrderService orders,
                                IRiderReminderService reminders) {
        this.identities = identities;
        this.orders = orders;
        this.reminders = reminders;
    }

    @GetMapping("/batches")
    public Object batches(HttpServletRequest request) {
        approved(request);
        var result = new LinkedHashMap<>(orders.batches());
        result.put("reminderTemplateId", reminders.templateId());
        return result;
    }

    @PostMapping("/batches/subscription")
    public Map<String, Boolean> subscribe(HttpServletRequest request) {
        reminders.subscribe(approved(request));
        return Map.of("ok", true);
    }

    private String approved(HttpServletRequest request) {
        return identities.approvedRider(identities.authenticate(ServletAuthUtils.bearerToken(request)));
    }
}
