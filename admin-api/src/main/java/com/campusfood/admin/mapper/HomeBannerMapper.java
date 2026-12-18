package com.campusfood.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campusfood.admin.domain.HomeBanner;
import org.apache.ibatis.annotations.Mapper;

/** 首页轮播图数据访问接口。 */
@Mapper
public interface HomeBannerMapper extends BaseMapper<HomeBanner> {
}
