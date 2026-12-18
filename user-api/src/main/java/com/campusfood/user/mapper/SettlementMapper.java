package com.campusfood.user.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 商户结算与骑手结算的到期订单扫描与欠款锁定接口。 */
@Mapper
public interface SettlementMapper {
    List<String> findDueMerchantOrderIds(@Param("scanAt") long scanAt);

    List<Map<String, Object>> lockDueMerchantOrder(@Param("scanAt") long scanAt, @Param("orderId") String orderId);

    List<Map<String, Object>> lockOutstandingDebts(@Param("merchantAccountId") String merchantAccountId);

    List<String> findDueRiderOrderIds(@Param("scanAt") long scanAt);

    List<Map<String, Object>> lockDueRiderOrder(@Param("scanAt") long scanAt, @Param("orderId") String orderId);
}
