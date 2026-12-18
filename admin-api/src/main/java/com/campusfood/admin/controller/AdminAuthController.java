package com.campusfood.admin.controller;

import static com.campusfood.admin.common.filter.AdminSessionFilter.API_PATH;
import static com.campusfood.admin.common.filter.AdminSessionFilter.BROWSER_HEADER;
import static com.campusfood.admin.common.filter.AdminSessionFilter.COOKIE_NAME;

import com.campusfood.admin.domain.dto.EncryptedPasswordRequest;
import com.campusfood.admin.domain.vo.PasswordChallengeVo;
import com.campusfood.admin.service.IAdminService;
import com.campusfood.admin.service.IPasswordTransportService;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** 管理员认证、会话与密码管理控制器。 */
@RestController
@RequestMapping("/api/admin/v1/auth")
public class AdminAuthController {
    private final IAdminService service;
    private final IPasswordTransportService transport;
    private final boolean secureSessionCookie;

    public AdminAuthController(IAdminService service, IPasswordTransportService transport,
                               @Value("${ADMIN_SESSION_COOKIE_SECURE:false}") boolean secureSessionCookie) {
        this.service = service;
        this.transport = transport;
        this.secureSessionCookie = secureSessionCookie;
    }

    @PostMapping("/password-challenge")
    public ResponseEntity<PasswordChallengeVo> passwordChallenge() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(transport.challenge());
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody EncryptedPasswordRequest body,
                                                     @RequestHeader(value = BROWSER_HEADER, required = false) String browser) {
        var login = service.login(body);
        var response = ResponseEntity.ok().cacheControl(CacheControl.noStore());
        if (!"1".equals(browser)) return response.body(login);
        return response.header(HttpHeaders.SET_COOKIE, sessionCookie((String) login.get("token"), IAdminService.SESSION_LIFETIME))
                .body(Map.of("user", login.get("user")));
    }

    @GetMapping("/session")
    public ResponseEntity<Map<String, Object>> session(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.session(authorization));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestHeader(value = BROWSER_HEADER, required = false) String browser) {
        if (!"1".equals(browser)) return ResponseEntity.ok(service.logout(authorization));
        try {
            service.logout(authorization);
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() != HttpStatus.UNAUTHORIZED) throw exception;
        }
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, sessionCookie("", Duration.ZERO))
                .body(Map.of("ok", true));
    }

    @PostMapping("/password")
    public ResponseEntity<Map<String, Object>> changePassword(@RequestBody EncryptedPasswordRequest body,
                                                              @RequestHeader(value = "Authorization", required = false) String authorization) {
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, sessionCookie("", Duration.ZERO))
                .body(service.changePassword(body, authorization));
    }

    private String sessionCookie(String value, Duration lifetime) {
        return ResponseCookie.from(COOKIE_NAME, value).path(API_PATH).httpOnly(true)
                .secure(secureSessionCookie).sameSite("Strict").maxAge(lifetime).build().toString();
    }
}
