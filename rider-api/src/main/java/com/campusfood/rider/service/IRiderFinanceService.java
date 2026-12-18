package com.campusfood.rider.service;

import java.util.List;
import java.util.Map;

/** 骑手收益汇总与提现记录查询服务接口。 */
public interface IRiderFinanceService {
    Map<String, Object> summary(String rider);

    List<Map<String, Object>> withdrawals(String rider, int offset);

    Map<String, Object> withdrawal(String rider, String id);
}
