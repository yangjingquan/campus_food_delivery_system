package com.campusfood.admin.service.impl;

import com.campusfood.admin.mapper.AuthorizationMapper;
import com.campusfood.admin.service.IAuthorizationService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** 根据当前启用的角色查询和校验管理员权限。 */
@Service
public class AuthorizationServiceImpl implements IAuthorizationService {
    private final AuthorizationMapper db;

    public AuthorizationServiceImpl(AuthorizationMapper db) {
        this.db = db;
    }

    @Override
    public List<String> permissions(String username) {
        return db.findPermissions(username);
    }

    @Override
    public List<String> roles(String username) {
        return db.findRoles(username);
    }

    @Override
    public void require(String username, String permission) {
        if (!permissions(username).contains(permission))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "没有此操作权限");
    }

    @Override
    public boolean active(String username) {
        Integer count = db.countActiveUser(username);
        return count != null && count == 1;
    }
}
