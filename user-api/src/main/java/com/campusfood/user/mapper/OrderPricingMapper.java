package com.campusfood.user.mapper;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 订单计费规则查询与结算快照记录接口。 */
@Mapper
public interface OrderPricingMapper {
    List<Map<String, Object>> findCurrentByMerchants(@Param("merchants") Collection<String> merchants);

    List<Map<String, Object>> findAppliedByOrderId(@Param("orderId") String orderId);

    int insertSettlementSnapshot(@Param("orderId") String orderId,
                                 @Param("eventType") String eventType,
                                 @Param("accountId") String accountId,
                                 @Param("ruleSource") String ruleSource,
                                 @Param("ruleVersion") long ruleVersion,
                                 @Param("feeMode") String feeMode,
                                 @Param("feeValue") int feeValue,
                                 @Param("foodMode") String foodMode,
                                 @Param("foodValue") int foodValue,
                                 @Param("deliveryMode") String deliveryMode,
                                 @Param("deliveryValue") int deliveryValue,
                                 @Param("foodBaseCents") long foodBaseCents,
                                 @Param("deliveryBaseCents") long deliveryBaseCents,
                                 @Param("originalDeliveryCents") long originalDeliveryCents,
                                 @Param("foodRefundedCents") long foodRefundedCents,
                                 @Param("deliveryRefundedCents") long deliveryRefundedCents,
                                 @Param("foodCommissionCents") long foodCommissionCents,
                                 @Param("deliveryCommissionCents") long deliveryCommissionCents,
                                 @Param("riderCalculationCommissionCents") long riderCalculationCommissionCents,
                                 @Param("riderDueCents") long riderDueCents,
                                 @Param("amountCents") long amountCents,
                                 @Param("settledAt") long settledAt,
                                 @Param("settlementWaitMinutes") int settlementWaitMinutes,
                                 @Param("eligibleAt") long eligibleAt);
}
