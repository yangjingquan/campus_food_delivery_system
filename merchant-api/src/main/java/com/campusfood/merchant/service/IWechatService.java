package com.campusfood.merchant.service;

import com.campusfood.domain.WechatIdentity;

/** 微信登录凭证换取服务接口。 */
public interface IWechatService {
    WechatIdentity exchange(String code);
}
