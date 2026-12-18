package com.campusfood.merchant.service;

import com.campusfood.merchant.domain.vo.PhotoVo;
import java.util.List;
import java.util.Map;

/** 商户订单、售后与小票服务接口。 */
public interface IOrderService {
    Map<String, Object> list(String merchant, String status, String keyword, int page);

    Map<String, Object> detail(String merchant, String id);

    List<Map<String, Object>> aftersales(String merchant, int page);

    PhotoVo aftersalePhoto(String merchant, String refundId);

    Map<String, Object> ticket(String merchant, String id);

    Map<String, Object> receipt(String merchant, String id);
}
