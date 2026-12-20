package com.campusfood.user.domain.dto;

/** 单笔订单的商户与骑手结算金额计算模型。 */
public record OrderSettlement(PricingApplied pricing, long food, long boxFee, long delivery, long paid, long refunded,
                              long foodRefunded, Long pickupCommission) {
    public boolean fullyRefunded() { return refunded > 0 && paid == refunded; }
    public long foodBase() { return food - foodRefunded; }
    public long deliveryRefunded() { return refunded - foodRefunded - (fullyRefunded() ? boxFee : 0); }
    public long deliveryBase() { return delivery - deliveryRefunded(); }
    public long foodCommission() { return fullyRefunded() ? 0 : pricing.rules().food().commission(foodBase()); }
    public long riderBase() { return fullyRefunded() ? delivery : deliveryBase(); }
    public long riderCalculationCommission() {
        return pickupCommission != null && riderBase() == delivery ? pickupCommission
            : pricing.rules().delivery().commission(riderBase());
    }
    public long deliveryCommission() { return fullyRefunded() ? 0 : riderCalculationCommission(); }
    public long merchantDue() { return fullyRefunded() ? 0 : foodBase() - foodCommission() + boxFee; }
    public long riderDue() { return riderBase() - riderCalculationCommission(); }
}
