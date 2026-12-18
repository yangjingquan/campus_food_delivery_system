package com.campusfood.admin.service;

import com.campusfood.domain.BusinessStates.Audit;
import java.util.List;
import java.util.Map;

/** 商户档案与入驻申请管理服务接口。 */
public interface IMerchantManagementService {
    Map<String, Object> action(String action, Map<?, ?> payload, String actor);

    List<Map<String, Object>> members(String id);

    Map<String, Object> reviewApplication(String applicationId, Map<?, ?> payload, Audit result,
                                          String reason, String actor);

    Map<String, Object> applicationPhoto(String applicationId);
}
