package com.campusfood.merchant.service;

import java.util.Map;

/** 用户端与管理端内部服务调用客户端接口。 */
public interface IDomainClient {
    Map<String, Object> orderingCode(String merchant);

    Map<String, Object> orderAction(String merchant, String order, String action);

    Map<String, Object> location(String merchant, String order);

    Map<String, Object> refund(String merchant, String order, Map<String, Object> body);

    Map<String, Object> withdraw(String accountId, long merchantIdentityId, Map<String, Object> body);
}
