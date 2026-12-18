package com.campusfood.rider.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.rider.domain.RiderSession;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;

/** 骑手会话单表数据访问接口。 */
@Mapper
public interface RiderSessionMapper extends BaseMapper<RiderSession> {
    default Optional<String> findActiveRiderId(String tokenHash, long now) {
        List<Object> ids = selectObjs(Wrappers.<RiderSession>lambdaQuery()
                .select(RiderSession::getRiderId)
                .eq(RiderSession::getTokenHash, tokenHash)
                .gt(RiderSession::getExpiresAt, now));
        return ids.isEmpty() || ids.get(0) == null ? Optional.empty() : Optional.of(ids.get(0).toString());
    }

    default int deleteExpired(long now) {
        return delete(Wrappers.<RiderSession>lambdaQuery()
                .le(RiderSession::getExpiresAt, now));
    }
}
