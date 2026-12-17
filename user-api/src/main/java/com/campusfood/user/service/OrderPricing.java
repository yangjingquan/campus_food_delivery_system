package com.campusfood.user.service;

import com.campusfood.domain.PricingRules;
import com.campusfood.domain.PricingRules.Mode;
import com.campusfood.domain.PricingRules.Rule;
import com.campusfood.user.dao.OrderPricingDao;
import com.campusfood.user.dao.OrderPricingRuleMapper;
import com.campusfood.user.entity.OrderPricingRule;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class OrderPricing {
    public record Applied(String source, long version, long defaultVersion, PricingRules rules,
                          int merchantWaitMinutes, int riderWaitMinutes) {}

    public record Timing(int waitMinutes, long eligibleAt) {
        public static Timing from(Map<String, Object> order) {
            return new Timing(Math.toIntExact(number(order, "wait_minutes")), number(order, "eligible_at"));
        }
    }

    public record Settlement(Applied pricing, long food, long delivery, long paid, long refunded,
                             long foodRefunded, Long pickupCommission) {
        public boolean fullyRefunded() { return refunded > 0 && paid == refunded; }
        public long foodBase() { return food - foodRefunded; }
        public long deliveryRefunded() { return refunded - foodRefunded; }
        public long deliveryBase() { return delivery - deliveryRefunded(); }
        public long foodCommission() { return fullyRefunded() ? 0 : pricing.rules().food().commission(foodBase()); }
        public long riderBase() { return fullyRefunded() ? delivery : deliveryBase(); }
        public long riderCalculationCommission() {
            return pickupCommission != null && riderBase() == delivery ? pickupCommission
                : pricing.rules().delivery().commission(riderBase());
        }
        public long deliveryCommission() { return fullyRefunded() ? 0 : riderCalculationCommission(); }
        public long merchantDue() { return foodBase() - foodCommission(); }
        public long riderDue() { return riderBase() - riderCalculationCommission(); }
    }

    private final OrderPricingDao pricingDao;
    private final OrderPricingRuleMapper pricingRuleMapper;

    public OrderPricing(OrderPricingDao pricingDao, OrderPricingRuleMapper pricingRuleMapper) {
        this.pricingDao = pricingDao;
        this.pricingRuleMapper = pricingRuleMapper;
    }

    public Map<String, Applied> current(Collection<String> merchants) {
        if (merchants.isEmpty()) return Map.of();
        var result = new HashMap<String, Applied>();
        for (Map<String, Object> row : pricingDao.findCurrentByMerchants(merchants)) {
            result.put(row.get("id").toString(), read(row));
        }
        return result;
    }

    public void lock(String orderId, Applied pricing) {
        var rules = pricing.rules();
        var entity = new OrderPricingRule();
        entity.setOrderId(orderId);
        entity.setSource(pricing.source());
        entity.setVersion(pricing.version());
        entity.setFeeMode(rules.fee().mode().name());
        entity.setFeeValue(rules.fee().value());
        entity.setFoodMode(rules.food().mode().name());
        entity.setFoodValue(rules.food().value());
        entity.setDeliveryMode(rules.delivery().mode().name());
        entity.setDeliveryValue(rules.delivery().value());
        pricingRuleMapper.insert(entity);
    }

    public Applied applied(String orderId) {
        List<Map<String, Object>> rows = pricingDao.findAppliedByOrderId(orderId);
        if (rows.isEmpty()) throw new IllegalStateException("订单缺少计费规则");
        return read(rows.getFirst());
    }

    public Settlement settlement(String id, Map<String, Object> order) {
        return new Settlement(applied(id), number(order, "food_cents"), number(order, "delivery_cents"),
            number(order, "paid_cents"), number(order, "refunded_cents"), number(order, "food_refunded_cents"),
            order.get("rider_commission_cents") instanceof Number n ? n.longValue() : null);
    }

    public void recordSettlement(String id, String event, String account, Settlement settlement,
                                 long amount, long now, Timing timing) {
        var applied = settlement.pricing();
        var rules = applied.rules();
        pricingDao.insertSettlementSnapshot(id, event, account, applied.source(), applied.version(),
            rules.fee().mode().name(), rules.fee().value(),
            rules.food().mode().name(), rules.food().value(),
            rules.delivery().mode().name(), rules.delivery().value(),
            settlement.foodBase(), settlement.deliveryBase(), settlement.delivery(), settlement.foodRefunded(),
            settlement.deliveryRefunded(), settlement.foodCommission(), settlement.deliveryCommission(),
            settlement.riderCalculationCommission(), settlement.riderDue(), amount, now, timing.waitMinutes(), timing.eligibleAt());
    }

    private static Applied read(Map<String, Object> row) {
        return new Applied(row.get("source").toString(), number(row, "version"), number(row, "default_version"),
            new PricingRules(rule(row, "fee"), rule(row, "food"), rule(row, "delivery")),
            Math.toIntExact(number(row, "merchant_settlement_wait_minutes")),
            Math.toIntExact(number(row, "rider_settlement_wait_minutes")));
    }

    private static Rule rule(Map<String, Object> row, String name) {
        return new Rule(Mode.valueOf(row.get(name + "_mode").toString()),
                Math.toIntExact(number(row, name + "_value")));
    }

    private static long number(Map<String, Object> order, String key) {
        return ((Number) order.get(key)).longValue();
    }
}
