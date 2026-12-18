package com.campusfood.merchant.service;

import com.campusfood.merchant.domain.dto.MerchantPrincipal;
import com.campusfood.merchant.domain.vo.PhotoVo;
import java.util.Map;

/** 商户店铺资料与营业配置服务接口。 */
public interface IStoreService {
    Map<String, Object> profile(MerchantPrincipal identity);

    void submit(MerchantPrincipal identity, Map<String, Object> body);

    PhotoVo storePhoto(MerchantPrincipal identity);

    void businessStatus(String id, Map<String, Object> body);

    void minimumOrder(String id, Map<String, Object> body);
}
