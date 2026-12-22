package com.campusfood.rider.service.impl;

import com.campusfood.domain.BusinessStates.Audit;
import com.campusfood.domain.BusinessStates.Availability;
import com.campusfood.domain.BusinessStates.Gender;
import com.campusfood.rider.common.utils.DeliveryAvailability;
import com.campusfood.rider.common.utils.Inputs;
import com.campusfood.rider.domain.FinanceAccount;
import com.campusfood.rider.domain.Rider;
import com.campusfood.rider.domain.RiderSession;
import com.campusfood.rider.mapper.FinanceAccountMapper;
import com.campusfood.rider.mapper.RiderIdentityMapper;
import com.campusfood.rider.mapper.RiderMapper;
import com.campusfood.rider.mapper.RiderSessionMapper;
import com.campusfood.rider.service.IRiderIdentityService;
import com.campusfood.rider.service.IWechatService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RiderIdentityServiceImpl implements IRiderIdentityService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Duration SESSION_LIFETIME = Duration.ofDays(7);
    private final RiderIdentityMapper identityMapper;
    private final RiderSessionMapper sessionMapper;
    private final RiderMapper riderMapper;
    private final FinanceAccountMapper financeAccountMapper;
    private final IWechatService wechat;

    public RiderIdentityServiceImpl(RiderIdentityMapper identityMapper,
                                    RiderSessionMapper sessionMapper,
                                    RiderMapper riderMapper,
                                    FinanceAccountMapper financeAccountMapper,
                                    IWechatService wechat) {
        this.identityMapper = identityMapper;
        this.sessionMapper = sessionMapper;
        this.riderMapper = riderMapper;
        this.financeAccountMapper = financeAccountMapper;
        this.wechat = wechat;
    }

    @Override
    @Transactional
    public Map<String, Object> login(String code) {
        var identity = wechat.exchange(Inputs.required(code, 256, "微信登录凭证"));
        String candidate = "R" + UUID.randomUUID().toString().replace("-", "").substring(0, 30);
        identityMapper.upsertIdentity(candidate, identity.appId(), identity.openId());
        String id = identityMapper.findIdByAppIdAndOpenid(identity.appId(), identity.openId());
        byte[] random = new byte[32];
        RANDOM.nextBytes(random);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        var session = new RiderSession();
        session.setTokenHash(hash(token));
        session.setRiderId(id);
        session.setExpiresAt(System.currentTimeMillis() + SESSION_LIFETIME.toMillis());
        sessionMapper.insert(session);
        return Map.of("token", token, "profile", profile(id));
    }

    @Override
    public String authenticate(String token) {
        return sessionMapper.findActiveRiderId(hash(requireToken(token)), System.currentTimeMillis())
                .orElseThrow(RiderIdentityServiceImpl::unauthorized);
    }

    @Override
    public void logout(String token) {
        sessionMapper.deleteById(hash(requireToken(token)));
    }

    @Scheduled(fixedDelay = 3_600_000)
    void removeExpiredSessions() {
        sessionMapper.deleteExpired(System.currentTimeMillis());
    }

    @Override
    public Map<String, Object> profile(String identityId) {
        var profile = identityMapper.findProfileByIdentityId(identityId);
        if (profile == null) throw unauthorized();
        if (profile.get("auditStatus") == null) {
            profile.put("auditStatus", Audit.NOT_ENROLLED.name());
        }
        return profile;
    }

    @Override
    public String approvedRider(String identityId) {
        var profile = profile(identityId);
        if (!Audit.APPROVED.is(profile.get("auditStatus"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "学生身份审核通过后才能开展配送");
        }
        return (String) profile.get("id");
    }

    @Override
    @Transactional
    public Map<String, Object> apply(String identityId, String name, String phone, Gender gender,
                                     Availability availability, String availableTime,
                                     MultipartFile studentCard) throws IOException {
        name = Inputs.required(name, 80, "姓名");
        phone = Inputs.required(phone, 20, "手机号");
        availableTime = DeliveryAvailability.validate(availability, availableTime);
        if (!phone.matches("1[3-9]\\d{9}")) {
            throw Inputs.invalid("请输入有效的手机号");
        }
        if (studentCard.isEmpty() || studentCard.getSize() > 4 * 1024 * 1024) {
            throw Inputs.invalid("请上传 4 MB 以内的学生证照片");
        }
        byte[] bytes = studentCard.getBytes();
        String type = imageType(bytes);

        // 同一微信身份串行提交，驳回后可重交，待审核和通过的资料禁止覆盖。
        String id = identityMapper.lockRiderIdForUpdate(identityId);
        boolean newProfile = id == null;
        if (newProfile) {
            id = identityId;
            // An unbound identity may already have owned a profile with the same id.
            if (riderMapper.existsById(id)) {
                id = "R" + UUID.randomUUID().toString().replace("-", "").substring(0, 30);
            }
        }
        var statuses = riderMapper.lockAuditStatuses(id);
        if (statuses.isEmpty()) {
            String now = LocalDateTime.now(ZoneId.of("Asia/Shanghai"))
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            var rider = new Rider();
            rider.setId(id);
            rider.setName(name);
            rider.setPhone(phone);
            rider.setGender(gender.name());
            rider.setAvailability(availability.name());
            rider.setAvailableTime(availableTime);
            rider.setAuditStatus("PENDING_REVIEW");
            rider.setJoinedAt(now);
            riderMapper.insert(rider);

            var account = new FinanceAccount();
            account.setId(id);
            account.setName(name);
            account.setType("RIDER");
            account.setStatus("ACCOUNT_ACTIVE");
            financeAccountMapper.insert(account);
        } else {
            if (!Audit.REJECTED.is(statuses.getFirst()) && !Audit.NOT_ENROLLED.is(statuses.getFirst())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "当前审核状态不可重复提交");
            }
            riderMapper.resubmitApplication(id, name, phone, gender.name(), availability.name(), availableTime);
            financeAccountMapper.updateName(id, name);
        }
        if (newProfile) {
            identityMapper.bindRiderProfile(identityId, id);
        }
        identityMapper.upsertStudentCard(id, type, bytes);
        return profile(identityId);
    }

    private static String imageType(byte[] bytes) {
        if (bytes.length > 8 && HexFormat.of().formatHex(bytes, 0, 8).equals("89504e470d0a1a0a")) {
            return "image/png";
        }
        if (bytes.length > 4 && HexFormat.of().formatHex(bytes, 0, 3).equals("ffd8ff")) {
            return "image/jpeg";
        }
        throw Inputs.invalid("学生证照片仅支持 JPEG 或 PNG");
    }

    private static String requireToken(String token) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) {
            throw unauthorized();
        }
        return token;
    }

    private static ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请重新进行微信登录");
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
