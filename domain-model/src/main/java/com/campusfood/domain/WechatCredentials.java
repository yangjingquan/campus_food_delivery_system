package com.campusfood.domain;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** 仅从同一版本的后台配置读取小程序凭据，避免切换 AppID 时混用密钥。 */
public record WechatCredentials(String appId, String appSecret) {
    public static WechatCredentials fromRow(Map<String, Object> row, String keyFile) {
        String appId = row == null ? "" : Objects.toString(row.get("user_app_id"), "").trim();
        if (!appId.matches("wx[0-9a-fA-F]{16}")) throw new IllegalArgumentException("小程序 AppID 无效");
        String secret = decrypt(keyFile, row.get("purpose"), row.get("nonce"), row.get("ciphertext"),
                row.get("key_fingerprint"), "user_appsecret");
        if (secret.isBlank()) throw new IllegalArgumentException("小程序 AppSecret 为空");
        return new WechatCredentials(appId, secret);
    }

    public static String decrypt(String keyFile, Object actualPurpose, Object nonceRaw,
            Object ciphertextRaw, Object fingerprintRaw, String purpose) {
        byte[] key = null;
        byte[] plain = null;
        try {
            if (!purpose.equals(actualPurpose) || !(nonceRaw instanceof byte[] nonce)
                    || !(ciphertextRaw instanceof byte[] ciphertext) || keyFile.isBlank()) {
                throw new IllegalArgumentException("微信密钥材料不完整");
            }
            key = Base64.getDecoder().decode(Files.readString(Path.of(keyFile), StandardCharsets.US_ASCII).trim());
            if (key.length != 32 || nonce.length != 12) throw new IllegalArgumentException("微信密钥格式错误");
            String fingerprint = Objects.toString(fingerprintRaw, "");
            String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(key));
            if (!fingerprint.isEmpty() && !MessageDigest.isEqual(fingerprint.getBytes(StandardCharsets.US_ASCII),
                    actual.getBytes(StandardCharsets.US_ASCII))) throw new IllegalArgumentException("微信主密钥不匹配");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD(purpose.getBytes(StandardCharsets.UTF_8));
            plain = cipher.doFinal(ciphertext);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception error) {
            throw new IllegalArgumentException("微信配置解密失败");
        } finally {
            if (key != null) Arrays.fill(key, (byte) 0);
            if (plain != null) Arrays.fill(plain, (byte) 0);
        }
    }

    @Override
    public String toString() {
        return "Credentials[appId=" + appId + ", appSecret=REDACTED]";
    }
}
