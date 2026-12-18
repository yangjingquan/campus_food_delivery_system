package com.campusfood.user.service;

import java.util.List;
import java.util.Map;

/** 骑手与商户微信商家转账服务接口。 */
public interface IRiderTransferService {
    void scan();

    void scanMerchant();

    List<Map<String, String>> reportsFor(String createdAt);
}
