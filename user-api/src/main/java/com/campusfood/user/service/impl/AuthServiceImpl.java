package com.campusfood.user.service.impl;

import com.campusfood.user.domain.UserProfile;
import com.campusfood.user.domain.UserSession;
import com.campusfood.user.domain.dto.Principal;
import com.campusfood.user.mapper.AuthMapper;
import com.campusfood.user.mapper.UserProfileMapper;
import com.campusfood.user.mapper.UserSessionMapper;
import com.campusfood.user.service.IAuthService;
import com.campusfood.user.service.IProfileService;
import com.campusfood.user.service.IWechatIdentityService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthServiceImpl implements IAuthService {
    private final UserProfileMapper userProfileMapper;
    private final UserSessionMapper userSessionMapper;
    private final AuthMapper authMapper;
    private final IWechatIdentityService wechatIdentityService;
    private final IProfileService profileService;
    private final SecureRandom random = new SecureRandom();
    @Value("${app.session-hours:24}") private int sessionHours;

    public AuthServiceImpl(UserProfileMapper userProfileMapper, UserSessionMapper userSessionMapper,
            AuthMapper authMapper, IWechatIdentityService wechatIdentityService, IProfileService profileService) {
        this.userProfileMapper = userProfileMapper;
        this.userSessionMapper = userSessionMapper;
        this.authMapper = authMapper;
        this.wechatIdentityService = wechatIdentityService;
        this.profileService = profileService;
    }

    @Override
    @Transactional
    public Map<String, Object> login(String code) {
        String openid = wechatIdentityService.exchangeCode(code);
        Long userId = userProfileMapper.findIdByOpenid(openid);
        if (userId == null) {
            try {
                var profile = new UserProfile();
                profile.setOpenid(openid);
                userProfileMapper.insert(profile);
            } catch (DuplicateKeyException ignored) {
                // A simultaneous login may have created the profile first.
            }
            userId = userProfileMapper.findIdByOpenid(openid);
        }

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expires = Instant.now().plus(sessionHours, ChronoUnit.HOURS);
        var session = new UserSession();
        session.setTokenHash(hash(token));
        session.setUserId(userId);
        session.setExpiresAt(Timestamp.from(expires));
        userSessionMapper.insert(session);
        return Map.of("token", token, "expiresAt", expires.toEpochMilli(), "user", profileService.get(userId));
    }

    @Override
    public Principal principal(String token) {
        if (token == null || token.length() < 20 || token.length() > 256) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "登录已失效，请重新登录");
        }
        var rows = authMapper.findActiveSession(hash(token));
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "登录已失效，请重新登录");
        return new Principal(((Number) rows.get(0).get("id")).longValue(), rows.get(0).get("display_name").toString());
    }

    @Override
    @Transactional
    public void logout(String token) {
        Principal user = principal(token);
        userSessionMapper.revoke(hash(token), user.userId());
    }

    private static String hash(String token) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 不可用", exception);
        }
    }
}
