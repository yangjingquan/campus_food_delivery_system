package com.campusfood.user.service;

import com.campusfood.user.domain.dto.Principal;
import java.util.Map;

/** 用户认证与会话服务接口。 */
public interface IAuthService {
    Map<String, Object> login(String code);

    Principal principal(String token);

    void logout(String token);
}
