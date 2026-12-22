package com.campusfood.rider.service;

import com.campusfood.domain.WechatIdentity;
import java.util.Map;

/** 微信登录换取 OpenID 与订阅消息发送服务接口。 */
public interface IWechatService {
    String appId();

    WechatIdentity exchange(String code);

    int sendReminder(String appId, String openid, String templateId, Map<String, Object> fields);
}
