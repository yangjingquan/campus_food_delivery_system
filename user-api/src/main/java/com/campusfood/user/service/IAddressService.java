package com.campusfood.user.service;

import java.util.List;
import java.util.Map;

/** 用户收餐地址服务接口。 */
public interface IAddressService {
    List<Map<String, Object>> list(long userId);

    Map<String, Object> create(long userId, Map<String, Object> body);

    Map<String, Object> update(long userId, String id, Map<String, Object> body);

    void delete(long userId, String id);

    Map<String, Object> require(long userId, String id);
}
