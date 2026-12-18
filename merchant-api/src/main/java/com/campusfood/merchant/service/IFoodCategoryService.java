package com.campusfood.merchant.service;

import com.campusfood.merchant.domain.vo.FoodCategoryVo;
import java.util.List;

/** 一级食品分类服务接口。 */
public interface IFoodCategoryService {
    List<FoodCategoryVo> list();

    List<String> names();

    void create(String name);

    void rename(long id, String name);

    void delete(long id);

    /** 保存商品期间锁定分类，避免分类改名或删除与商品写入冲突。 */
    String requireForProduct(String name);
}
