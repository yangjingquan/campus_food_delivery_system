package com.campusfood.admin.service;

import java.util.Map;

/** 平台打印服务配置接口。 */
public interface IPrintingSettingsService {
    Map<String, Object> current();

    Map<String, Object> save(Map<?, ?> payload, String actor);
}
