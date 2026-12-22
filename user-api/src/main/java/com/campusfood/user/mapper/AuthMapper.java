package com.campusfood.user.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 用户会话认证关联查询接口。 */
@Mapper
public interface AuthMapper {
    int registerIdentity(@Param("appId") String appId, @Param("openid") String openid);

    Long findIdentity(@Param("appId") String appId, @Param("openid") String openid);

    List<Map<String, Object>> findActiveSession(@Param("tokenHash") String tokenHash);
}
