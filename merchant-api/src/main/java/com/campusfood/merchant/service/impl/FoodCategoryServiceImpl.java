package com.campusfood.merchant.service.impl;

import com.campusfood.merchant.common.utils.Inputs;
import com.campusfood.merchant.domain.FoodCategory;
import com.campusfood.merchant.domain.vo.FoodCategoryVo;
import com.campusfood.merchant.mapper.FoodCategoryMapper;
import com.campusfood.merchant.service.IFoodCategoryService;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** 维护一级食品分类，商品关联由数据库约束保障。 */
@Service
public class FoodCategoryServiceImpl implements IFoodCategoryService {
    private final FoodCategoryMapper categoryMapper;

    public FoodCategoryServiceImpl(FoodCategoryMapper categoryMapper) {
        this.categoryMapper = categoryMapper;
    }

    @Override
    public List<FoodCategoryVo> list() {
        return categoryMapper.listWithProductCount();
    }

    @Override
    public List<String> names() {
        return categoryMapper.listNonBlankNames();
    }

    @Override
    public void create(String name) {
        try {
            var category = new FoodCategory();
            category.setName(validate(name));
            categoryMapper.insert(category);
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该分类名称已存在");
        }
    }

    @Override
    public void rename(long id, String name) {
        try {
            requireChanged(categoryMapper.renameById(id, validate(name)));
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该分类名称已存在");
        }
    }

    @Override
    public void delete(long id) {
        try {
            requireChanged(categoryMapper.deleteById(id));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "请先将关联商品移到其他分类");
        }
    }

    @Override
    public String requireForProduct(String name) {
        return categoryMapper.findNameForShare(name).stream().findFirst()
                .orElseThrow(() -> Inputs.invalid("食品分类已变更，请刷新后重新选择"));
    }

    private static String validate(String name) {
        String normalized = name == null ? "" : name.strip();
        if (normalized.isEmpty() || normalized.length() > 40 || normalized.equals("全部")) {
            throw Inputs.invalid("分类名称须为 1 至 40 个字符，且不能使用「全部」");
        }
        return normalized;
    }

    private static void requireChanged(int rows) {
        if (rows == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "食品分类不存在");
    }
}
