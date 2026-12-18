package com.campusfood.admin.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 小程序用户目录聚合分页查询接口。 */
@Mapper
public interface UserDirectoryMapper {
    long count(@Param("role") String role, @Param("appId") String appId, @Param("keyword") String keyword);

    List<Map<String, Object>> list(@Param("role") String role, @Param("appId") String appId, @Param("keyword") String keyword,
                                   @Param("limit") int limit, @Param("offset") long offset);
}
