package com.campusfood.rider.service;

import java.util.Map;

/** 下游业务域（user-api / admin-api）内部调用服务接口。 */
public interface IDomainClient {
    Map<String, Object> pickup(String rider, String token);

    Map<String, Object> complete(String rider, String order, byte[] photo);

    Map<String, Object> location(String rider, String order, Map<String, Object> body);

    Map<String, Object> withdraw(String rider, long amountCents, String requestKey);
}
