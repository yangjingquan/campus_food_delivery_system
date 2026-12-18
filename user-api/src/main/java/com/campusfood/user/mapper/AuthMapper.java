package com.campusfood.user.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 用户会话认证关联查询接口。 */
@Mapper
public interface AuthMapper {
    List<Map<String, Object>> findActiveSession(@Param("tokenHash") String tokenHash);
}
