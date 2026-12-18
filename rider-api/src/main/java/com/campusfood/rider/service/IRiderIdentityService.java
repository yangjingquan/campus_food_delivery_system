package com.campusfood.rider.service;

import com.campusfood.domain.BusinessStates.Availability;
import com.campusfood.domain.BusinessStates.Gender;
import java.io.IOException;
import java.util.Map;
import org.springframework.web.multipart.MultipartFile;

/** 骑手微信认证、会话管理与实名申请服务接口。 */
public interface IRiderIdentityService {
    Map<String, Object> login(String code);

    String authenticate(String token);

    void logout(String token);

    Map<String, Object> profile(String identityId);

    String approvedRider(String identityId);

    Map<String, Object> apply(String identityId, String name, String phone, Gender gender,
                              Availability availability, String availableTime,
                              MultipartFile studentCard) throws IOException;
}
