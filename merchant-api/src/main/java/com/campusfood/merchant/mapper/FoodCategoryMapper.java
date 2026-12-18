package com.campusfood.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.merchant.domain.FoodCategory;
import com.campusfood.merchant.domain.vo.FoodCategoryVo;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 一级食品分类数据访问接口。 */
@Mapper
public interface FoodCategoryMapper extends BaseMapper<FoodCategory> {
    List<FoodCategoryVo> listWithProductCount();

    List<String> listNonBlankNames();

    List<String> findNameForShare(@Param("name") String name);

    default int renameById(long id, String name) {
        return update(null, Wrappers.<FoodCategory>lambdaUpdate()
                .set(FoodCategory::getName, name)
                .eq(FoodCategory::getId, id));
    }
}
