package com.campusfood.rider.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.rider.domain.RiderIdentity;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 骑手微信身份、档案关联查询及学生证凭证数据访问接口。 */
@Mapper
public interface RiderIdentityMapper extends BaseMapper<RiderIdentity> {
    Map<String, Object> findProfileByIdentityId(@Param("id") String id);

    int upsertIdentity(@Param("id") String id, @Param("appId") String appId, @Param("openid") String openid);

    String lockRiderIdForUpdate(@Param("id") String id);

    int upsertStudentCard(@Param("riderId") String riderId,
                          @Param("mediaType") String mediaType,
                          @Param("imageData") byte[] imageData);

    default String findIdByAppIdAndOpenid(String appId, String openid) {
        List<Object> ids = selectObjs(Wrappers.<RiderIdentity>lambdaQuery()
                .select(RiderIdentity::getId)
                .eq(RiderIdentity::getAppId, appId)
                .eq(RiderIdentity::getOpenid, openid));
        return ids.isEmpty() || ids.get(0) == null ? null : ids.get(0).toString();
    }

    default int bindRiderProfile(String identityId, String riderId) {
        return update(null, Wrappers.<RiderIdentity>lambdaUpdate()
                .set(RiderIdentity::getRiderId, riderId)
                .eq(RiderIdentity::getId, identityId));
    }
}
