package com.campusfood.rider.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

/** 微信配置与密钥关联查询接口。 */
@Mapper
public interface WechatConfigurationMapper {
    List<Map<String, Object>> findLatestUserConfig();
}
