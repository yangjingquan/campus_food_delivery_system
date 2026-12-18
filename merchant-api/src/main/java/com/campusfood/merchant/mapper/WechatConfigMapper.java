package com.campusfood.merchant.mapper;

import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

/** 微信统一小程序配置查询接口。 */
@Mapper
public interface WechatConfigMapper {
    Map<String, Object> findLatestConfig();
}
