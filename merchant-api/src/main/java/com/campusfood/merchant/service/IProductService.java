package com.campusfood.merchant.service;

import com.campusfood.merchant.domain.vo.PhotoVo;
import java.util.List;
import java.util.Map;

/** 商户与管理端商品服务接口。 */
public interface IProductService {
    List<Map<String, Object>> list(String merchant);

    void reorder(String merchant, Map<String, Object> body);

    void adminReorder(String merchant, Map<String, Object> body);

    Map<String, Object> adminCatalog(String keyword, String merchantId, String availability,
            int requestedPage, int requestedPageSize);

    PhotoVo adminPhoto(String id);

    PhotoVo photo(String merchant, String id);

    List<Map<String, Object>> history(String merchant, String id);

    Map<String, String> save(String merchant, String id, Map<String, Object> body);

    Map<String, String> adminSave(String id, Map<String, Object> body);

    void availability(String merchant, String id, Map<String, Object> body);

    void adminAvailability(String id, Map<String, Object> body);

    void adminDelete(String id);
}
