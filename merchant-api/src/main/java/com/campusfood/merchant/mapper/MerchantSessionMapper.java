package com.campusfood.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.merchant.domain.MerchantSession;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 商户身份与会话数据访问接口。 */
@Mapper
public interface MerchantSessionMapper extends BaseMapper<MerchantSession> {
    void ensureIdentity(@Param("appId") String appId, @Param("openId") String openId);

    long identityId(@Param("appId") String appId, @Param("openId") String openId);

    Map<String, Object> findActive(@Param("hash") String hash, @Param("now") long now);

    default void save(String hash, long identityId, long expiresAt) {
        var session = new MerchantSession();
        session.setTokenHash(hash);
        session.setIdentityId(identityId);
        session.setExpiresAt(expiresAt);
        insert(session);
    }

    default void revoke(String hash) {
        deleteById(hash);
    }

    default void expire(long now) {
        delete(Wrappers.<MerchantSession>lambdaQuery().le(MerchantSession::getExpiresAt, now));
    }
}
