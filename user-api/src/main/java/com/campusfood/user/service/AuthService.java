package com.campusfood.user.service;

import com.campusfood.user.dao.AuthDao;
import com.campusfood.user.dao.UserProfileMapper;
import com.campusfood.user.dao.UserSessionMapper;
import com.campusfood.user.dto.Principal;
import com.campusfood.user.entity.UserProfile;
import com.campusfood.user.entity.UserSession;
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
public class AuthService {
    private final UserProfileMapper userProfiles;
    private final UserSessionMapper userSessions;
    private final AuthDao authDao;
    private final WechatIdentityService wechat;
    private final ProfileService profiles;
    private final SecureRandom random = new SecureRandom();
    @Value("${app.session-hours:24}") private int sessionHours;

    public AuthService(UserProfileMapper userProfiles, UserSessionMapper userSessions, AuthDao authDao,
            WechatIdentityService wechat, ProfileService profiles) {
        this.userProfiles = userProfiles;
        this.userSessions = userSessions;
        this.authDao = authDao;
        this.wechat = wechat;
        this.profiles = profiles;
    }

    @Transactional
    public Map<String, Object> login(String code) {
        String openid = wechat.exchangeCode(code);
        Long userId = userProfiles.findIdByOpenid(openid);
        if (userId == null) {
            try {
                var profile = new UserProfile();
                profile.setOpenid(openid);
                userProfiles.insert(profile);
            } catch (DuplicateKeyException ignored) {
                // A simultaneous login may have created the profile first.
            }
            userId = userProfiles.findIdByOpenid(openid);
        }

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expires = Instant.now().plus(sessionHours, ChronoUnit.HOURS);
        var session = new UserSession();
        session.setTokenHash(hash(token));
        session.setUserId(userId);
        session.setExpiresAt(Timestamp.from(expires));
        userSessions.insert(session);
        return Map.of("token", token, "expiresAt", expires.toEpochMilli(), "user", profiles.get(userId));
    }

    public Principal principal(String token) {
        if (token == null || token.length() < 20 || token.length() > 256) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "登录已失效，请重新登录");
        }
        var rows = authDao.findActiveSession(hash(token));
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "登录已失效，请重新登录");
        return new Principal(((Number) rows.get(0).get("id")).longValue(), rows.get(0).get("display_name").toString());
    }

    @Transactional
    public void logout(String token) {
        Principal user = principal(token);
        userSessions.revoke(hash(token), user.userId());
    }

    private static String hash(String token) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 不可用", exception);
        }
    }
}
