package com.campusfood.user.service;

/** 微信登录凭证换取身份服务接口。 */
public interface IWechatIdentityService {
    String exchangeCode(String code);
}
