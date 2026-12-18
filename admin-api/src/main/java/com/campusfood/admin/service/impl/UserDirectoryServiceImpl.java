package com.campusfood.admin.service.impl;

import com.campusfood.admin.domain.vo.UserDirectoryPageVo;
import com.campusfood.admin.mapper.UserDirectoryMapper;
import com.campusfood.admin.service.IAdminService;
import com.campusfood.admin.service.IUserDirectoryService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** 小程序用户目录查询服务实现。 */
@Service
public class UserDirectoryServiceImpl implements IUserDirectoryService {
    private static final Set<String> ROLES = Set.of("", "user", "merchant", "rider");
    private final IAdminService admins;
    private final UserDirectoryMapper users;
    private final String appId;

    public UserDirectoryServiceImpl(IAdminService admins, UserDirectoryMapper users,
                                    @Value("${app.wechat-app-id}") String appId) {
        this.admins = admins;
        this.users = users;
        this.appId = appId;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public UserDirectoryPageVo list(String authorization, String role, String keyword, int page, int pageSize) {
        admins.requirePermission(authorization, "user.view");
        String search = keyword.strip();
        if (!ROLES.contains(role) || search.length() > 120 || page < 1 || pageSize < 1 || pageSize > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "用户列表筛选或分页参数无效");
        }
        long total = users.count(role, appId, search);
        int currentPage = (int) Math.min(page, Math.max(1, (total - 1) / pageSize + 1));
        List<Map<String, Object>> rows = total == 0 ? List.of()
            : users.list(role, appId, search, pageSize, (long) (currentPage - 1) * pageSize);
        return new UserDirectoryPageVo(rows, total, currentPage, pageSize);
    }
}
