package com.campusfood.admin.service;

import java.util.Map;

/** 商户打印机配置服务接口。 */
public interface IMerchantPrinterSettingsService {
    Map<String, Object> current(String merchantId);

    Map<String, Object> save(Map<?, ?> payload, String actor);
}
