package com.campusfood.user.domain.dto;

/** 微信小程序登录凭据（脱敏 toString）。 */
public record WechatCredentials(String appId, String appSecret) {
    @Override
    public String toString() {
        return "Credentials[appId=" + appId + ", appSecret=REDACTED]";
    }
}
