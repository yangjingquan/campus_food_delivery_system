package com.campusfood.merchant.service;

import java.util.Map;

/** 商户接单自动打印与手动补打任务服务接口。 */
public interface IPrintingService {
    Map<String, Object> device(String merchant);

    Map<String, Object> bind(String merchant);

    void prepareAcceptance(String merchant, String orderId);

    Map<String, Object> reprint(String merchant, String orderId, Map<String, Object> body);

    Map<String, Object> latest(String merchant, String orderId);

    void process();
}
