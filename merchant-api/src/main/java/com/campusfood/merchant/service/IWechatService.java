package com.campusfood.merchant.service;

/** 微信登录凭证换取服务接口。 */
public interface IWechatService {
    String appId();

    String exchange(String code);
}
