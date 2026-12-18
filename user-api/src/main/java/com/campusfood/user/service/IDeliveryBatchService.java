package com.campusfood.user.service;

/** 配送批次与超时待取预警服务接口。 */
public interface IDeliveryBatchService {
    void recordArrival(String orderId, long now);

    void flagOverdue();
}
