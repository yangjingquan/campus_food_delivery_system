package com.campusfood.admin.service;

import java.util.Map;

/** 骑手档案维护与身份绑定服务接口。 */
public interface IRiderManagementService {
    Map<String, Object> action(String action, Map<?, ?> payload, String actor);
}
