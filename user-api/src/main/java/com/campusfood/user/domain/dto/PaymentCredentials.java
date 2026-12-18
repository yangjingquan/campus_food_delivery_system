package com.campusfood.user.domain.dto;

/** 微信支付及转账所需的版本化密钥材料（脱敏 toString）。 */
public record PaymentCredentials(long version, String appId, String merchant, String serial, String publicKeyId,
        String callback, String apiKey, String merchantKey, String publicKey) {
    @Override
    public String toString() {
        return "PaymentCredentials[version=" + version + "]";
    }
}
