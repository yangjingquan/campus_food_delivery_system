package com.campusfood.rider.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.rider.domain.RiderSession;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 骑手会话数据访问接口。 */
@Mapper
public interface RiderSessionMapper extends BaseMapper<RiderSession> {
    Optional<String> findActiveRiderId(@Param("tokenHash") String tokenHash, @Param("now") long now);

    default int deleteExpired(long now) {
        return delete(Wrappers.<RiderSession>lambdaQuery()
                .le(RiderSession::getExpiresAt, now));
    }
}
