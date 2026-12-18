package com.campusfood.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.admin.domain.AdminUser;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 管理员角色、权限及关联关系的数据访问接口。 */
@Mapper
public interface AuthorizationMapper extends BaseMapper<AdminUser> {
    List<String> findPermissions(@Param("username") String username);

    List<String> findRoles(@Param("username") String username);

    default Integer countActiveUser(String username) {
        return Math.toIntExact(selectCount(Wrappers.<AdminUser>lambdaQuery()
                .eq(AdminUser::getUsername, username).eq(AdminUser::getEnabled, true)));
    }

    List<Map<String, Object>> listRoles();

    List<Map<String, Object>> listPermissions();

    List<Map<String, Object>> listRolePermissions();

    void insertRole(@Param("code") String code, @Param("name") String name, @Param("description") String description);

    void updateRole(@Param("code") String code, @Param("name") String name, @Param("description") String description);

    void deleteRole(@Param("code") String code);

    int countAssignedUsers(@Param("code") String code);

    void clearPermissions(@Param("code") String code);

    void insertPermission(@Param("code") String code, @Param("permission") String permission);

    void revokeSessionsForRole(@Param("code") String code);
}
