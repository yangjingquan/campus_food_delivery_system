package com.campusfood.user.controller;

import com.campusfood.user.common.utils.ServletAuthUtils;
import com.campusfood.user.domain.dto.NicknameRequest;
import com.campusfood.user.domain.vo.ProfileVo;
import com.campusfood.user.service.IAuthService;
import com.campusfood.user.service.IProfileService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 用户个人资料与头像控制器。 */
@RestController
@RequestMapping("/api/user/v1")
public class UserProfileController {
    private final IAuthService authService;
    private final IProfileService profileService;

    public UserProfileController(IAuthService authService, IProfileService profileService) {
        this.authService = authService;
        this.profileService = profileService;
    }

    @GetMapping("/me")
    public ProfileVo me(HttpServletRequest request) {
        return profileService.get(requireUserId(request));
    }

    @PostMapping(path = "/me", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProfileVo updateProfile(HttpServletRequest request, @RequestParam(required = false) String displayName,
            @RequestParam(required = false) MultipartFile avatar) {
        return profileService.update(requireUserId(request), displayName, avatar);
    }

    @PutMapping(path = "/me", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ProfileVo updateNickname(HttpServletRequest request, @RequestBody NicknameRequest body) {
        return profileService.update(requireUserId(request), body.displayName(), null);
    }

    @GetMapping("/me/avatar")
    public ResponseEntity<byte[]> avatar(HttpServletRequest request) {
        var avatar = profileService.avatar(requireUserId(request));
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(avatar.mediaType()))
            .cacheControl(CacheControl.noStore())
            .header("X-Content-Type-Options", "nosniff")
            .body(avatar.data());
    }

    private long requireUserId(HttpServletRequest request) {
        return authService.principal(ServletAuthUtils.bearerToken(request)).userId();
    }
}
