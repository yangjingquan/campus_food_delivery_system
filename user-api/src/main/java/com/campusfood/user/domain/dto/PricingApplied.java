package com.campusfood.user.domain.dto;

import com.campusfood.domain.PricingRules;

/** 订单适用的计费与结算等待规则快照。 */
public record PricingApplied(String source, long version, long defaultVersion, PricingRules rules,
                             int merchantWaitMinutes, int riderWaitMinutes) {}
