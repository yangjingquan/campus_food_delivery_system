package com.campusfood.admin.service;

import java.util.List;

/** 管理员角色与权限查询及校验服务接口。 */
public interface IAuthorizationService {
    List<String> permissions(String username);

    List<String> roles(String username);

    void require(String username, String permission);

    boolean active(String username);
}
