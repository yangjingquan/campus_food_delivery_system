package com.campusfood.admin.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 小程序商户与骑手身份绑定服务接口。 */
public interface IMiniProgramAccountService {
    static String userNumber(Map<?, ?> payload) {
        Object value = payload.get("userNumber");
        String number = value == null ? "" : value.toString().strip();
        if (number.isEmpty()) return number;
        try {
            if (number.matches("[1-9][0-9]{0,18}") && Long.parseLong(number) > 0) return number;
        } catch (NumberFormatException ignored) {
            // A number larger than the profile primary key range cannot identify an account.
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "小程序用户编号无效");
    }

    static String newRiderIdentity() {
        return "R" + UUID.randomUUID().toString().replace("-", "").substring(0, 30);
    }

    static String unbindReason(Map<?, ?> payload) {
        Object value = payload.get("reason");
        if (value instanceof String reason && !reason.isBlank() && reason.strip().length() <= 500) return reason.strip();
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请填写 1 至 500 字的解绑原因");
    }

    static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    long merchantIdentity(String userNumber);

    String riderIdentity(String userNumber);

    String merchantProfile(long identityId);

    String riderProfile(String identityId);

    List<Map<String, Object>> merchantMembers(String merchantId);

    void bindMerchant(long identityId, String merchantId, String actor);

    void bindRider(String identityId, String riderId, String actor);

    void requireSettledWithdrawals(String profileId);
}
