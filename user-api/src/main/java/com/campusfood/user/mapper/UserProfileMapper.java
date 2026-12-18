package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.UserProfile;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** 用户资料单表数据访问接口。 */
@Mapper
public interface UserProfileMapper extends BaseMapper<UserProfile> {
    default Long findIdByOpenid(String openid) {
        List<Object> ids = selectObjs(Wrappers.<UserProfile>lambdaQuery()
                .select(UserProfile::getId)
                .eq(UserProfile::getOpenid, openid));
        return ids.isEmpty() ? null : ((Number) ids.get(0)).longValue();
    }

    default Long lockById(long userId) {
        List<Object> ids = selectObjs(Wrappers.<UserProfile>lambdaQuery()
                .select(UserProfile::getId)
                .eq(UserProfile::getId, userId)
                .last("FOR UPDATE"));
        return ids.isEmpty() ? null : ((Number) ids.get(0)).longValue();
    }

    default String findOpenidById(long userId) {
        List<Object> openids = selectObjs(Wrappers.<UserProfile>lambdaQuery()
                .select(UserProfile::getOpenid)
                .eq(UserProfile::getId, userId));
        return openids.isEmpty() ? null : (String) openids.get(0);
    }

    default UserProfile findProfileById(long userId) {
        return selectOne(Wrappers.<UserProfile>lambdaQuery()
                .select(UserProfile::getId, UserProfile::getDisplayName, UserProfile::getAvatarMediaType)
                .eq(UserProfile::getId, userId));
    }

    default UserProfile findAvatarById(long userId) {
        return selectOne(Wrappers.<UserProfile>lambdaQuery()
                .select(UserProfile::getAvatarData, UserProfile::getAvatarMediaType)
                .eq(UserProfile::getId, userId)
                .isNotNull(UserProfile::getAvatarMediaType));
    }

    default int updateDisplayName(long userId, String displayName) {
        return update(null, Wrappers.<UserProfile>lambdaUpdate()
                .set(UserProfile::getDisplayName, displayName)
                .eq(UserProfile::getId, userId));
    }

    default int updateAvatar(long userId, String displayName, byte[] avatarData, String mediaType) {
        var wrapper = Wrappers.<UserProfile>lambdaUpdate()
                .set(UserProfile::getAvatarData, avatarData)
                .set(UserProfile::getAvatarMediaType, mediaType)
                .eq(UserProfile::getId, userId);
        if (displayName != null) {
            wrapper.set(UserProfile::getDisplayName, displayName);
        }
        return update(null, wrapper);
    }
}
