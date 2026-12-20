package com.campusfood.user.service;

import com.campusfood.user.domain.dto.OrderSettlement;
import com.campusfood.user.domain.dto.PricingApplied;
import com.campusfood.user.domain.dto.SettlementTiming;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** 订单计费规则与结算快照服务接口。 */
public interface IOrderPricingService {
    Map<String, PricingApplied> current(Collection<String> merchants);

    /** 商户按本次结算商品首次出现的顺序排列。 */
    Map<String, PricingApplied> forCheckout(List<String> merchants);

    void lock(String orderId, PricingApplied pricing);

    PricingApplied applied(String orderId);

    OrderSettlement settlement(String id, Map<String, Object> order);

    void recordSettlement(String id, String event, String account, OrderSettlement settlement,
                          long amount, long now, SettlementTiming timing);
}
