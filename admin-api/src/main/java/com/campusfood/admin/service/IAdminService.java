package com.campusfood.admin.service;

import com.campusfood.admin.domain.dto.AdminActionRequest;
import com.campusfood.admin.domain.dto.EncryptedPasswordRequest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 管理员身份、权限和业务操作服务接口。 */
public interface IAdminService {
    Duration SESSION_LIFETIME = Duration.ofHours(48);

    static void validatePassword(String password) {
        if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "密码至少 12 个字符，UTF-8 编码不超过 72 字节");
        }
    }

    String requirePermission(String authHeader, String permission);

    String requirePermissionForAccessChange(String authHeader, String permission);

    Map<String, Object> login(EncryptedPasswordRequest encrypted);

    Map<String, Object> session(String authHeader);

    Map<String, Object> logout(String authHeader);

    Map<String, Object> changePassword(EncryptedPasswordRequest encrypted, String authHeader);

    Map<String, Object> workspace(String section, String authHeader);

    Map<String, Object> overview(String authHeader);

    Map<String, Object> merchantPhoto(String id, String authHeader);

    Map<String, Object> riderStudentCard(String id, String authHeader);

    Map<String, Object> merchantMembers(String id, String authHeader);

    Map<String, Object> merchantPrinter(String id, String authHeader);

    Map<String, Object> merchantPricing(String id, String authHeader);

    byte[] pickupQr(String id, String authHeader);

    Map<String, Object> settlementSnapshots(String id, String authHeader);

    Map<String, Object> action(AdminActionRequest body, String authHeader);
}
