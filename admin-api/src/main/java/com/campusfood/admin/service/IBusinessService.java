package com.campusfood.admin.service;

import java.util.Map;

/** 运营概览、业务查询及运营配置服务接口。 */
public interface IBusinessService {
    byte[] pickupQr(String id);

    Map<String, Object> overview();

    Map<String, Object> workspace(String section);

    Map<String, Object> withdrawals(boolean hasMerchantChannel);

    Map<String, Object> action(String type, Map<?, ?> payload, String actor);
}
