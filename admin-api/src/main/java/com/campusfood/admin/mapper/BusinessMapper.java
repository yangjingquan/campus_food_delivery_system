package com.campusfood.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.admin.domain.BusinessOrder;
import com.campusfood.domain.BusinessStates.Fulfillment;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 运营概览、订单、财务查询及运营配置的数据访问接口。 */
@Mapper
public interface BusinessMapper extends BaseMapper<BusinessOrder> {
    List<Map<String, Object>> listOrders();

    List<Map<String, Object>> listOrderNotes(@Param("orderId") Object orderId);

    default String awaitingRiderOrderId(String id) {
        BusinessOrder order = selectOne(Wrappers.<BusinessOrder>lambdaQuery().select(BusinessOrder::getId)
                .eq(BusinessOrder::getId, id)
                .eq(BusinessOrder::getFulfillStatus, Fulfillment.AWAITING_RIDER)
                .eq(BusinessOrder::getFulfillmentType, "delivery"));
        return order == null ? null : order.getId();
    }

    Long sumPaid();

    default Integer countOrdersInPeriod(long start, long end) {
        return Math.toIntExact(selectCount(Wrappers.<BusinessOrder>lambdaQuery()
                .ge(BusinessOrder::getPaidAt, start).lt(BusinessOrder::getPaidAt, end)));
    }

    List<Map<String, Object>> listRefunds();

    List<Map<String, Object>> listWithdrawals(@Param("hasMerchantChannel") boolean hasMerchantChannel);

    List<Map<String, Object>> listAccounts();

    List<Map<String, Object>> listLedger();

    List<Map<String, Object>> listJournal();

    List<Map<String, Object>> listDebts();

    List<Map<String, Object>> listOperationsConfigs();

    List<Map<String, String>> listPeakPeriods(@Param("configId") Object configId);

    int insertPeakPeriod(@Param("configId") long configId, @Param("start") String start, @Param("end") String end);

    int insertOrderNote(@Param("orderId") Object orderId, @Param("actor") String actor, @Param("note") String note);

    int insertOperationsConfig(@Param("fee") int fee, @Param("additionalMerchantFeeCents") int additionalMerchantFeeCents,
                               @Param("foodRate") BigDecimal foodRate,
                               @Param("deliveryRate") BigDecimal deliveryRate,
                               @Param("feeBps") Integer feeBps, @Param("foodFixed") Integer foodFixed,
                               @Param("deliveryFixed") Integer deliveryFixed,
                               @Param("regularBatch") int regularBatch, @Param("peakBatch") int peakBatch,
                               @Param("serviceStart") String serviceStart, @Param("serviceEnd") String serviceEnd,
                               @Param("peakStart") String peakStart, @Param("peakEnd") String peakEnd,
                               @Param("acceptTimeout") int acceptTimeout,
                               @Param("reminderInterval") int reminderInterval,
                               @Param("merchantSettlementWaitMinutes") int merchantSettlementWaitMinutes,
                               @Param("riderSettlementWaitMinutes") int riderSettlementWaitMinutes,
                               @Param("actor") String actor);

    default Integer countRecordById(String table, String id) {
        if (!"business_order".equals(table)) throw new IllegalArgumentException("Invalid order table");
        return countOrderById(id);
    }

    default Integer countOrderById(String id) {
        return Math.toIntExact(selectCount(Wrappers.<BusinessOrder>lambdaQuery().eq(BusinessOrder::getId, id)));
    }

    int insertAudit(@Param("actor") String actor, @Param("action") String action, @Param("targetId") Object targetId,
                    @Param("beforeState") String beforeState, @Param("afterState") String afterState,
                    @Param("reason") String reason);

    default Integer countOrders() {
        return Math.toIntExact(selectCount(Wrappers.<BusinessOrder>lambdaQuery()));
    }

    default Integer countDeliveringOrders() {
        return Math.toIntExact(selectCount(Wrappers.<BusinessOrder>lambdaQuery()
                .in(BusinessOrder::getFulfillStatus, Fulfillment.DELIVERING, Fulfillment.AWAITING_RIDER)));
    }

    default Integer countInterventionOrders() {
        return Math.toIntExact(selectCount(Wrappers.<BusinessOrder>lambdaQuery().eq(BusinessOrder::getIntervene, true)));
    }
}
