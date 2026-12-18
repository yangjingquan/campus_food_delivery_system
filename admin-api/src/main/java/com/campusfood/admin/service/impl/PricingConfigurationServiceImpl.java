package com.campusfood.admin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.admin.domain.Merchant;
import com.campusfood.admin.domain.MerchantPricingRule;
import com.campusfood.admin.mapper.BusinessMapper;
import com.campusfood.admin.mapper.MerchantMapper;
import com.campusfood.admin.mapper.MerchantPricingRuleMapper;
import com.campusfood.admin.service.IPricingConfigurationService;
import com.campusfood.domain.PricingRules;
import com.campusfood.domain.PricingRules.Mode;
import com.campusfood.domain.PricingRules.Rule;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** 商户计费规则与订单结算快照服务实现。 */
@Service
public class PricingConfigurationServiceImpl implements IPricingConfigurationService {
    private final MerchantMapper merchants;
    private final MerchantPricingRuleMapper pricingRules;
    private final BusinessMapper audit;

    public PricingConfigurationServiceImpl(MerchantMapper merchants, MerchantPricingRuleMapper pricingRules,
                                           BusinessMapper audit) {
        this.merchants = merchants;
        this.pricingRules = pricingRules;
        this.audit = audit;
    }

    @Override
    public Map<String, Object> merchant(String id) {
        requireMerchant(id, false);
        return currentMerchant(id);
    }

    private Map<String, Object> currentMerchant(String id) {
        MerchantPricingRule rule = pricingRules.selectById(id);
        if (rule == null) return Map.of("version", 0, "enabled", false);
        var rules = new PricingRules(
                new Rule(Mode.valueOf(rule.getFeeMode()), rule.getFeeValue()),
                new Rule(Mode.valueOf(rule.getFoodMode()), rule.getFoodValue()),
                new Rule(Mode.valueOf(rule.getDeliveryMode()), rule.getDeliveryValue()));
        return Map.of("version", rule.getVersion(), "enabled", rule.getEnabled(), "pricing", rules);
    }

    @Override
    @Transactional
    public Map<String, Object> saveMerchant(Map<?, ?> payload, String actor) {
        String id = Objects.toString(payload.get("id"), "");
        requireMerchant(id, true);
        var current = currentMerchant(id);
        long previous = ((Number) current.get("version")).longValue();
        if (!Long.toString(previous).equals(Objects.toString(payload.get("version")))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该商户规则已更新，请刷新后重试");
        }
        if (!(payload.get("enabled") instanceof Boolean enabled)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择是否启用商户规则");
        }
        var rules = IPricingConfigurationService.parse(payload.get("pricing"));
        long version = previous + 1;
        MerchantPricingRule entity = new MerchantPricingRule();
        entity.setMerchantId(id);
        entity.setVersion(version);
        entity.setEnabled(enabled);
        entity.setFeeMode(rules.fee().mode().name());
        entity.setFeeValue(rules.fee().value());
        entity.setFoodMode(rules.food().mode().name());
        entity.setFoodValue(rules.food().value());
        entity.setDeliveryMode(rules.delivery().mode().name());
        entity.setDeliveryValue(rules.delivery().value());
        entity.setUpdatedBy(actor);
        if (previous == 0) {
            pricingRules.insert(entity);
        } else {
            pricingRules.updateById(entity);
        }
        audit.insertAudit(actor, "merchant.save-pricing", id, Long.toString(previous), Long.toString(version),
            "enabled=" + enabled + ", pricing=" + rules);
        return Map.of("version", version, "enabled", enabled, "pricing", rules);
    }

    @Override
    public List<Map<String, Object>> snapshots(String orderId) {
        return pricingRules.listSettlementSnapshots(orderId);
    }

    private void requireMerchant(String id, boolean lock) {
        boolean found = lock
                ? merchants.lockStore(id) != null
                : merchants.exists(Wrappers.<Merchant>lambdaQuery()
                        .eq(Merchant::getId, id).isNull(Merchant::getDeletedAt));
        if (!found) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "商户不存在");
    }
}
