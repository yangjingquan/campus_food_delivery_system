package com.campusfood.user.service;

import com.campusfood.domain.WechatIdentity;

/** 微信登录凭证换取身份服务接口。 */
public interface IWechatIdentityService {
    WechatIdentity exchangeCode(String code);
}
