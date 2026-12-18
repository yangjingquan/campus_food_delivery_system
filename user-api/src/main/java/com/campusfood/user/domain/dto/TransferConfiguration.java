package com.campusfood.user.domain.dto;

/** 当前生效的微信商家转账配置版本与 AppID。 */
public record TransferConfiguration(long version, String appId) {}
