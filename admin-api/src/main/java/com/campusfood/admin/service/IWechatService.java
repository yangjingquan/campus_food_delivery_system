package com.campusfood.admin.service;

import java.util.Map;

/** 微信配置版本与操作审计服务接口。 */
public interface IWechatService {
    Map<String, Object> workspace();

    Map<String, Object> action(String type, Map<?, ?> payload, String actor);
}
