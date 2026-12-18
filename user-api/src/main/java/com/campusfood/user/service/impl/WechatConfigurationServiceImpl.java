package com.campusfood.user.service.impl;

import com.campusfood.user.domain.WechatConfig;
import com.campusfood.user.domain.WechatSecret;
import com.campusfood.user.domain.dto.PaymentCredentials;
import com.campusfood.user.domain.dto.TransferConfiguration;
import com.campusfood.user.domain.dto.WechatCredentials;
import com.campusfood.user.mapper.WechatConfigMapper;
import com.campusfood.user.mapper.WechatConfigurationMapper;
import com.campusfood.user.mapper.WechatSecretMapper;
import com.campusfood.user.service.IWechatConfigurationService;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Reads the current user mini-program configuration saved by the admin service. */
@Service
public class WechatConfigurationServiceImpl implements IWechatConfigurationService {
    private final WechatConfigMapper configMapper;
    private final WechatSecretMapper secretMapper;
    private final WechatConfigurationMapper configurationMapper;
    private final String source;
    private final String fallbackAppId;
    private final String fallbackSecret;
    private final String keyFile;

    public WechatConfigurationServiceImpl(WechatConfigMapper configMapper, WechatSecretMapper secretMapper,
            WechatConfigurationMapper configurationMapper,
            @Value("${app.wechat.configuration-source:environment}") String source,
            @Value("${app.wechat.app-id:}") String fallbackAppId,
            @Value("${app.wechat.app-secret:}") String fallbackSecret,
            @Value("${app.wechat-master-key-file:}") String keyFile) {
        if (!"database".equals(source) && !"environment".equals(source)) {
            throw new IllegalArgumentException("Invalid WeChat configuration source");
        }
        this.configMapper = configMapper;
        this.secretMapper = secretMapper;
        this.configurationMapper = configurationMapper;
        this.source = source;
        this.fallbackAppId = fallbackAppId;
        this.fallbackSecret = fallbackSecret;
        this.keyFile = keyFile;
    }

    @Override
    public String currentAppId() {
        if (!"database".equals(source)) return fallbackAppId;
        WechatConfig config = configMapper.findLatestAppId();
        return config == null ? fallbackAppId : appId(config.getUserAppId());
    }

    @Override
    public WechatCredentials credentials() {
        if (!"database".equals(source)) return checked(fallbackAppId, fallbackSecret);
        List<Map<String, Object>> rows = configurationMapper.findLatestUserConfig();
        if (rows.isEmpty()) throw unavailable();
        Map<String, Object> row = rows.get(0);
        return checked(appId(row.get("user_app_id")), decrypt(row.get("purpose"), row.get("nonce"),
                row.get("ciphertext"), row.get("key_fingerprint"), "user_appsecret"));
    }

    @Override
    public Long currentPaymentVersion() {
        if (!"database".equals(source)) return null;
        WechatConfig config = configMapper.findLatestPaymentConfig();
        if (config == null) return null;
        for (String value : List.of(
                Objects.toString(config.getUserAppId(), ""),
                Objects.toString(config.getMerchantNo(), ""),
                Objects.toString(config.getSerialNo(), ""),
                Objects.toString(config.getPublicKeyId(), ""),
                Objects.toString(config.getPaymentCallback(), ""))) {
            if (value.isBlank()) return null;
        }
        if (config.getApiV3SecretId() == null || config.getMerchantPrivateSecretId() == null
                || config.getWechatPublicSecretId() == null) {
            return null;
        }
        return config.getId();
    }

    @Override
    public PaymentCredentials payment(long version) {
        WechatConfig row = configMapper.selectById(version);
        if (row == null) throw IWechatConfigurationService.paymentUnavailable();
        return new PaymentCredentials(version, appId(row.getUserAppId()), required(row.getMerchantNo()),
            required(row.getSerialNo()), required(row.getPublicKeyId()), required(row.getPaymentCallback()),
            paymentSecret(row.getApiV3SecretId(), "api_v3"),
            paymentSecret(row.getMerchantPrivateSecretId(), "merchant_private"),
            paymentSecret(row.getWechatPublicSecretId(), "wechat_public"));
    }

    @Override
    public TransferConfiguration currentTransferConfiguration() {
        WechatConfig config = configMapper.findLatestTransferConfig();
        if (config == null) return null;
        for (String value : List.of(
                Objects.toString(config.getUserAppId(), ""),
                Objects.toString(config.getMerchantNo(), ""),
                Objects.toString(config.getSerialNo(), ""),
                Objects.toString(config.getPublicKeyId(), ""))) {
            if (value.isBlank()) return null;
        }
        if (config.getMerchantPrivateSecretId() == null || config.getWechatPublicSecretId() == null) {
            return null;
        }
        return new TransferConfiguration(config.getId(), config.getUserAppId());
    }

    /** 新转账使用统一 AppID；已记录渠道的转账按其配置版本与 AppID 查单。 */
    @Override
    public PaymentCredentials transferPayment(long version, boolean merchant, String appId) {
        WechatConfig row = configMapper.selectById(version);
        if (row == null) throw IWechatConfigurationService.paymentUnavailable();
        String historicalAppId = Objects.toString(merchant ? row.getMerchantAppId() : row.getRiderAppId(), "");
        if (appId.isBlank() || (!appId.equals(row.getUserAppId()) && !appId.equals(historicalAppId))) {
            throw IWechatConfigurationService.paymentUnavailable();
        }
        return new PaymentCredentials(version, appId, required(row.getMerchantNo()),
            required(row.getSerialNo()), required(row.getPublicKeyId()), "", "",
            paymentSecret(row.getMerchantPrivateSecretId(), "merchant_private"),
            paymentSecret(row.getWechatPublicSecretId(), "wechat_public"));
    }

    private String paymentSecret(Long secretId, String purpose) {
        WechatSecret secret = secretMapper.findSecretById(secretId);
        if (secret == null) throw IWechatConfigurationService.paymentUnavailable();
        return decrypt(secret.getPurpose(), secret.getNonce(), secret.getCiphertext(), secret.getKeyFingerprint(), purpose);
    }

    private static String required(String value) {
        String trimmed = Objects.toString(value, "").trim();
        if (trimmed.isEmpty()) throw IWechatConfigurationService.paymentUnavailable();
        return trimmed;
    }

    private String decrypt(Object actualPurpose, Object nonceRaw, Object ciphertextRaw, Object fingerprintRaw, String purpose) {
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
            throw "user_appsecret".equals(purpose) ? unavailable() : IWechatConfigurationService.paymentUnavailable();
        } finally {
            if (key != null) Arrays.fill(key, (byte) 0);
            if (plain != null) Arrays.fill(plain, (byte) 0);
        }
    }

    private String appId(Object raw) {
        String configured = Objects.toString(raw, "").trim();
        return configured.isEmpty() ? fallbackAppId : configured;
    }

    private static WechatCredentials checked(String appId, String secret) {
        if (appId == null || appId.isBlank() || secret == null || secret.isBlank()) throw unavailable();
        return new WechatCredentials(appId, secret);
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "微信登录尚未配置有效的 AppID 和 AppSecret");
    }
}
