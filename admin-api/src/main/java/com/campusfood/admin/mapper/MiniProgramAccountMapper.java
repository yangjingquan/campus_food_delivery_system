package com.campusfood.admin.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 小程序商户与骑手微信身份关联数据访问接口。 */
@Mapper
public interface MiniProgramAccountMapper {
    int upsertMerchantIdentity(@Param("appId") String appId, @Param("openId") String openId);

    Long lockMerchantIdentityId(@Param("appId") String appId, @Param("openId") String openId);

    int upsertRiderIdentity(@Param("id") String id, @Param("appId") String appId, @Param("openId") String openId);

    String lockRiderIdentityId(@Param("appId") String appId, @Param("openId") String openId);

    String findLatestUserAppId();

    String findUserOpenId(@Param("userId") long userId, @Param("appId") String appId);

    List<Map<String, Object>> lockMerchantIdentityProfile(@Param("identityId") long identityId);

    List<Map<String, Object>> lockRiderIdentityProfile(@Param("identityId") String identityId);

    List<Map<String, Object>> listMerchantMembers(@Param("merchantId") String merchantId);

    int bindMerchantIdentity(@Param("merchantId") String merchantId, @Param("identityId") long identityId);

    int bindRiderIdentity(@Param("riderId") String riderId, @Param("identityId") String identityId);
}
