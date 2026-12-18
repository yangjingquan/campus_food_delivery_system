package com.campusfood.admin.service;

import com.campusfood.admin.domain.dto.AdministratorAccessRequest;
import com.campusfood.admin.domain.dto.EncryptedPasswordRequest;
import com.campusfood.admin.domain.dto.RoleAccessRequest;
import java.util.List;
import java.util.Map;

/** 管理后台账号、角色和授权配置服务接口。 */
public interface IAdministratorAccessService {
    Map<String, Object> list(String auth);

    List<Map<String, Object>> audit(String auth);

    Map<String, Object> createAdministrator(EncryptedPasswordRequest encrypted, String auth);

    Map<String, Object> updateAdministrator(long id, AdministratorAccessRequest body, String auth);

    Map<String, Object> resetPassword(long id, EncryptedPasswordRequest encrypted, String auth);

    Map<String, Object> saveRole(String code, RoleAccessRequest body, String auth);

    Map<String, Object> deleteRole(String code, String auth);
}
