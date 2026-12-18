package com.campusfood.admin.service;

/** 运营敏感凭据加密存储服务接口。 */
public interface IConfigurationSecretService {
    Long encrypt(String purpose, String content);
}
