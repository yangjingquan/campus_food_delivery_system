package com.campusfood.domain;

/** 保留本次换取 OpenID 实际使用的 AppID，身份落库时不再二次读取最新配置。 */
public record WechatIdentity(String appId, String openId) {
    @Override
    public String toString() {
        return "WechatIdentity[appId=" + appId + ", openId=REDACTED]";
    }
}
