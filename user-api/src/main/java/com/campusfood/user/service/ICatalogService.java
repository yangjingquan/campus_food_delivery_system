package com.campusfood.user.service;

import com.campusfood.user.domain.vo.PhotoVo;
import java.util.List;
import java.util.Map;

/** 平台配置、商户目录与商品图片服务接口。 */
public interface ICatalogService {
    Map<String, Object> config();

    PhotoVo photo(boolean product, String id);

    List<String> categories();

    List<Map<String, Object>> catalog(String keyword, String category, String merchantId);
}
