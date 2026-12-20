package com.campusfood.user.service.impl;

import com.campusfood.domain.PricingRules;
import com.campusfood.domain.PricingRules.Mode;
import com.campusfood.domain.PricingRules.Rule;
import com.campusfood.user.domain.OrderPricingRule;
import com.campusfood.user.domain.dto.OrderSettlement;
import com.campusfood.user.domain.dto.PricingApplied;
import com.campusfood.user.domain.dto.SettlementTiming;
import com.campusfood.user.mapper.OrderPricingMapper;
import com.campusfood.user.mapper.OrderPricingRuleMapper;
import com.campusfood.user.service.IOrderPricingService;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class OrderPricingServiceImpl implements IOrderPricingService {
    private final OrderPricingMapper orderPricingMapper;
    private final OrderPricingRuleMapper orderPricingRuleMapper;

    public OrderPricingServiceImpl(OrderPricingMapper orderPricingMapper, OrderPricingRuleMapper orderPricingRuleMapper) {
        this.orderPricingMapper = orderPricingMapper;
        this.orderPricingRuleMapper = orderPricingRuleMapper;
    }

    @Override
    public Map<String, PricingApplied> current(Collection<String> merchants) {
        return loadCurrent(merchants, null);
    }

    @Override
    public Map<String, PricingApplied> forCheckout(List<String> merchants) {
        return merchants.isEmpty() ? Map.of() : loadCurrent(merchants, merchants.getFirst());
    }

    private Map<String, PricingApplied> loadCurrent(Collection<String> merchants, String firstMerchant) {
        if (merchants.isEmpty()) return Map.of();
        var result = new HashMap<String, PricingApplied>();
        for (Map<String, Object> row : orderPricingMapper.findCurrentByMerchants(merchants)) {
            String id = row.get("id").toString();
            // 同一次查询读取全局加收费和商户抽成，避免并发发布配置时混用版本。
            boolean additional = firstMerchant != null && !firstMerchant.equals(id);
            result.put(id, read(row, additional));
        }
        return result;
    }

    @Override
    public void lock(String orderId, PricingApplied pricing) {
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
        orderPricingRuleMapper.insert(entity);
    }

    @Override
    public PricingApplied applied(String orderId) {
        List<Map<String, Object>> rows = orderPricingMapper.findAppliedByOrderId(orderId);
        if (rows.isEmpty()) throw new IllegalStateException("订单缺少计费规则");
        return read(rows.getFirst(), false);
    }

    @Override
    public OrderSettlement settlement(String id, Map<String, Object> order) {
        return new OrderSettlement(applied(id), number(order, "food_cents"), number(order, "box_fee_cents"),
            number(order, "delivery_cents"),
            number(order, "paid_cents"), number(order, "refunded_cents"), number(order, "food_refunded_cents"),
            order.get("rider_commission_cents") instanceof Number n ? n.longValue() : null);
    }

    @Override
    public void recordSettlement(String id, String event, String account, OrderSettlement settlement,
                                 long amount, long now, SettlementTiming timing) {
        var applied = settlement.pricing();
        var rules = applied.rules();
        orderPricingMapper.insertSettlementSnapshot(id, event, account, applied.source(), applied.version(),
            rules.fee().mode().name(), rules.fee().value(),
            rules.food().mode().name(), rules.food().value(),
            rules.delivery().mode().name(), rules.delivery().value(),
            settlement.foodBase(), settlement.deliveryBase(), settlement.delivery(), settlement.foodRefunded(),
            settlement.deliveryRefunded(), settlement.foodCommission(), settlement.deliveryCommission(),
            settlement.riderCalculationCommission(), settlement.riderDue(), amount, now, timing.waitMinutes(), timing.eligibleAt());
    }

    private static PricingApplied read(Map<String, Object> row, boolean additional) {
        Rule fee = additional ? PricingRules.fixed(Math.toIntExact(number(row, "additional_merchant_fee_cents")))
            : rule(row, "fee");
        return new PricingApplied(row.get("source").toString(), number(row, "version"), number(row, "default_version"),
            new PricingRules(fee, rule(row, "food"), rule(row, "delivery")),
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
