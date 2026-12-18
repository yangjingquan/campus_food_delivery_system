package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.UserSession;
import org.apache.ibatis.annotations.Mapper;

/** 用户会话单表数据访问接口。 */
@Mapper
public interface UserSessionMapper extends BaseMapper<UserSession> {
    default int revoke(String tokenHash, long userId) {
        return update(null, Wrappers.<UserSession>lambdaUpdate()
                .set(UserSession::getRevoked, true)
                .eq(UserSession::getTokenHash, tokenHash)
                .eq(UserSession::getUserId, userId));
    }
}
