package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.HomeBanner;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** 首页轮播图数据访问接口。 */
@Mapper
public interface HomeBannerMapper extends BaseMapper<HomeBanner> {
    default List<HomeBanner> listOrdered() {
        return selectList(Wrappers.<HomeBanner>lambdaQuery()
                .select(HomeBanner::getId, HomeBanner::getName, HomeBanner::getLinkType,
                        HomeBanner::getLinkUrl, HomeBanner::getImageVersion)
                .orderByDesc(HomeBanner::getSortOrder, HomeBanner::getId));
    }

    default HomeBanner findImageById(long id) {
        return selectOne(Wrappers.<HomeBanner>lambdaQuery()
                .select(HomeBanner::getImageData, HomeBanner::getMediaType)
                .eq(HomeBanner::getId, id));
    }
}
