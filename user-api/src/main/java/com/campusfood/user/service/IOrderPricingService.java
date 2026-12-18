package com.campusfood.user.service;

import com.campusfood.user.domain.dto.OrderSettlement;
import com.campusfood.user.domain.dto.PricingApplied;
import com.campusfood.user.domain.dto.SettlementTiming;
import java.util.Collection;
import java.util.Map;

/** 订单计费规则与结算快照服务接口。 */
public interface IOrderPricingService {
    Map<String, PricingApplied> current(Collection<String> merchants);

    void lock(String orderId, PricingApplied pricing);

    PricingApplied applied(String orderId);

    OrderSettlement settlement(String id, Map<String, Object> order);

    void recordSettlement(String id, String event, String account, OrderSettlement settlement,
                          long amount, long now, SettlementTiming timing);
}
