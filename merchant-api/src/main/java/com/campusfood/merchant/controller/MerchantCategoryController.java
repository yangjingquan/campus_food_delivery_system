package com.campusfood.merchant.controller;

import com.campusfood.merchant.common.utils.ServletAuthUtils;
import com.campusfood.merchant.service.IFoodCategoryService;
import com.campusfood.merchant.service.ISessionService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 商户商品分类查询控制器。 */
@RestController
@RequestMapping("/api/merchant/v1")
public class MerchantCategoryController {
    private final ISessionService sessions;
    private final IFoodCategoryService categories;

    public MerchantCategoryController(ISessionService sessions, IFoodCategoryService categories) {
        this.sessions = sessions;
        this.categories = categories;
    }

    @GetMapping("/products/categories")
    public List<String> productCategories(HttpServletRequest request) {
        sessions.require(ServletAuthUtils.bearerToken(request)).approvedStore();
        return categories.names();
    }
}
