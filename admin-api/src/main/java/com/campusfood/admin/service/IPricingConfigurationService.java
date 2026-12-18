package com.campusfood.admin.service;

import com.campusfood.domain.PricingRules;
import com.campusfood.domain.PricingRules.Mode;
import com.campusfood.domain.PricingRules.Rule;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 商户计费规则与订单结算快照服务接口。 */
public interface IPricingConfigurationService {
    static PricingRules parse(Object input) {
        if (!(input instanceof Map<?, ?> values)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请填写三项计费规则");
        }
        return new PricingRules(
                parseRule(values.get("fee"), "配送费"),
                parseRule(values.get("food"), "餐品平台抽成"),
                parseRule(values.get("delivery"), "配送费平台抽成"));
    }

    private static Rule parseRule(Object value, String label) {
        try {
            if (value instanceof Map<?, ?> rule && rule.get("value") instanceof Number number) {
                return new Rule(Mode.valueOf(Objects.toString(rule.get("mode"), "")),
                        Integer.parseInt(number.toString()));
            }
        } catch (IllegalArgumentException ignored) {
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + "的计费方式或数值无效");
    }

    Map<String, Object> merchant(String id);

    Map<String, Object> saveMerchant(Map<?, ?> payload, String actor);

    List<Map<String, Object>> snapshots(String orderId);
}
