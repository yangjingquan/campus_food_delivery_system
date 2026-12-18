package com.campusfood.admin.service;

import com.campusfood.admin.domain.dto.EncryptedPasswordRequest;
import com.campusfood.admin.domain.vo.PasswordChallengeVo;

/** 管理员密码请求传输加密服务接口。 */
public interface IPasswordTransportService {
    PasswordChallengeVo challenge();

    <T> T decrypt(EncryptedPasswordRequest body, String path, Class<T> type);
}
