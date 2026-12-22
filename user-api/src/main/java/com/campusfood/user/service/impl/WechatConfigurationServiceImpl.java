package com.campusfood.user.service.impl;

import com.campusfood.domain.WechatCredentials;
import com.campusfood.user.domain.WechatConfig;
import com.campusfood.user.domain.WechatSecret;
import com.campusfood.user.domain.dto.PaymentCredentials;
import com.campusfood.user.domain.dto.TransferConfiguration;
import com.campusfood.user.mapper.WechatConfigMapper;
import com.campusfood.user.mapper.WechatConfigurationMapper;
import com.campusfood.user.mapper.WechatSecretMapper;
import com.campusfood.user.service.IWechatConfigurationService;
import java.util.List;
import java.util.Objects;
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
    private final String keyFile;

    public WechatConfigurationServiceImpl(WechatConfigMapper configMapper, WechatSecretMapper secretMapper,
            WechatConfigurationMapper configurationMapper,
            @Value("${app.wechat-master-key-file:}") String keyFile) {
        this.configMapper = configMapper;
        this.secretMapper = secretMapper;
        this.configurationMapper = configurationMapper;
        this.keyFile = keyFile;
    }

    @Override
    public String currentAppId() {
        WechatConfig config = configMapper.findLatestAppId();
        return config == null ? "" : Objects.toString(config.getUserAppId(), "").trim();
    }

    @Override
    public WechatCredentials credentials() {
        var rows = configurationMapper.findLatestUserConfig();
        if (rows.isEmpty()) throw unavailable();
        try {
            return WechatCredentials.fromRow(rows.getFirst(), keyFile);
        } catch (IllegalArgumentException invalidConfig) {
            throw unavailable();
        }
    }

    @Override
    public Long currentPaymentVersion() {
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
        return new PaymentCredentials(version, required(row.getUserAppId()), required(row.getMerchantNo()),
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
        try {
            return WechatCredentials.decrypt(keyFile, secret.getPurpose(), secret.getNonce(),
                    secret.getCiphertext(), secret.getKeyFingerprint(), purpose);
        } catch (IllegalArgumentException invalidConfig) {
            throw IWechatConfigurationService.paymentUnavailable();
        }
    }

    private static String required(String value) {
        String trimmed = Objects.toString(value, "").trim();
        if (trimmed.isEmpty()) throw IWechatConfigurationService.paymentUnavailable();
        return trimmed;
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "微信登录尚未配置有效的 AppID 和 AppSecret");
    }
}
