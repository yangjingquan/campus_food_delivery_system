package com.campusfood.user.domain.dto;

import java.util.Map;

/** 订单结算等待时长与可结算时间戳。 */
public record SettlementTiming(int waitMinutes, long eligibleAt) {
    public static SettlementTiming from(Map<String, Object> order) {
        return new SettlementTiming(
                Math.toIntExact(((Number) order.get("wait_minutes")).longValue()),
                ((Number) order.get("eligible_at")).longValue());
    }
}
