package com.campusfood.merchant.service.impl;

import com.campusfood.merchant.common.utils.Inputs;
import com.campusfood.merchant.common.utils.ServletAuthUtils;
import com.campusfood.merchant.domain.dto.MerchantPrincipal;
import com.campusfood.merchant.mapper.MerchantSessionMapper;
import com.campusfood.merchant.service.ISessionService;
import com.campusfood.merchant.service.IWechatService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SessionServiceImpl implements ISessionService {
    private final MerchantSessionMapper sessions;
    private final IWechatService wechat;
    private final SecureRandom random = new SecureRandom();

    public SessionServiceImpl(MerchantSessionMapper sessions, IWechatService wechat) {
        this.sessions = sessions;
        this.wechat = wechat;
    }

    @Override
    public Map<String, Object> login(Map<String, Object> body) {
        var identity = wechat.exchange(Inputs.text(body, "code", "微信登录凭证", 256, true));
        sessions.ensureIdentity(identity.appId(), identity.openId());
        long identityId = sessions.identityId(identity.appId(), identity.openId());
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        long expiresAt = System.currentTimeMillis() + Duration.ofHours(24).toMillis();
        sessions.save(digest(token), identityId, expiresAt);
        return Map.of("token", token, "expiresAt", expiresAt);
    }

    @Override
    public MerchantPrincipal require(String token) {
        Map<String, Object> row = sessions.findActive(digest(normalizeToken(token)), System.currentTimeMillis());
        if (row == null) throw unauthorized();
        return new MerchantPrincipal(((Number) row.get("id")).longValue(), (String) row.get("merchant_id"),
                (String) row.get("audit_status"));
    }

    @Override
    public void logout(String token) {
        sessions.revoke(digest(normalizeToken(token)));
    }

    @Scheduled(fixedDelay = 3600000)
    public void expireSessions() {
        sessions.expire(System.currentTimeMillis());
    }

    private static String normalizeToken(String raw) {
        if (raw == null) throw unauthorized();
        if (raw.startsWith("Bearer ")) {
            return ServletAuthUtils.extractBearerToken(raw);
        }
        if (!raw.matches("[A-Za-z0-9_-]{43}")) {
            throw unauthorized();
        }
        return raw;
    }

    private static ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请重新登录商户小程序");
    }

    private static String digest(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
