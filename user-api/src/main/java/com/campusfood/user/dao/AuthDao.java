package com.campusfood.user.dao;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 用户会话认证关联查询接口。 */
@Mapper
public interface AuthDao {
    List<Map<String, Object>> findActiveSession(@Param("tokenHash") String tokenHash);
}
