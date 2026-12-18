package com.campusfood.rider.controller;

import com.campusfood.domain.BusinessStates.Availability;
import com.campusfood.domain.BusinessStates.Gender;
import com.campusfood.rider.common.utils.ServletAuthUtils;
import com.campusfood.rider.service.IRiderIdentityService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 骑手档案查询与实名入驻申请控制器。 */
@RestController
@RequestMapping("/api/rider/v1")
public class RiderProfileController {
    private final IRiderIdentityService identities;

    public RiderProfileController(IRiderIdentityService identities) {
        this.identities = identities;
    }

    @GetMapping("/profile")
    public Object profile(HttpServletRequest request) {
        return identities.profile(identities.authenticate(ServletAuthUtils.bearerToken(request)));
    }

    @PostMapping("/profile/application")
    public Object apply(HttpServletRequest request,
                        @RequestParam String name,
                        @RequestParam String phone,
                        @RequestParam Gender gender,
                        @RequestParam Availability availability,
                        @RequestParam(defaultValue = "") String availableTime,
                        @RequestParam MultipartFile studentCard) throws IOException {
        String identityId = identities.authenticate(ServletAuthUtils.bearerToken(request));
        return identities.apply(identityId, name, phone, gender, availability, availableTime, studentCard);
    }
}
