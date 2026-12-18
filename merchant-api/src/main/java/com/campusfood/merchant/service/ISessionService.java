package com.campusfood.merchant.service;

import com.campusfood.merchant.domain.dto.MerchantPrincipal;
import java.util.Map;

/** 商户认证与会话服务接口。 */
public interface ISessionService {
    Map<String, Object> login(Map<String, Object> body);

    MerchantPrincipal require(String token);

    void logout(String token);
}
