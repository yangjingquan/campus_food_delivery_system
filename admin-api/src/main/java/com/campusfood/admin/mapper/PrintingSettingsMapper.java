package com.campusfood.admin.mapper;

import com.campusfood.admin.domain.dto.PrintingCredentials;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 平台打印服务配置数据访问接口。 */
@Mapper
public interface PrintingSettingsMapper {
    PrintingCredentials current();

    PrintingCredentials lockCurrent();

    void save(@Param("appId") String appId, @Param("secretId") Long secretId);
}
