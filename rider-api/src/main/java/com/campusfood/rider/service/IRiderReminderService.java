package com.campusfood.rider.service;

/** 骑手待领餐订阅提醒服务接口。 */
public interface IRiderReminderService {
    String templateId();

    void subscribe(String rider);
}
