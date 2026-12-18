package com.campusfood.rider.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 骑手配送订单、批次与送达凭证关联查询接口。 */
@Mapper
public interface RiderOrderMapper {
    List<Map<String, Object>> listOwnedOrders(@Param("rider") String rider,
                                              @Param("scope") String scope,
                                              @Param("limit") int limit,
                                              @Param("offset") int offset);

    List<Map<String, Object>> findOwnedOrder(@Param("rider") String rider, @Param("orderId") String orderId);

    Map<String, Object> findActiveContact(@Param("orderId") String orderId);

    List<Map<String, Object>> findCompletedContact(@Param("orderId") String orderId, @Param("rider") String rider);

    List<Map<String, Object>> listOrderProducts(@Param("orderId") String orderId);

    List<Map<String, Object>> listOrderRefunds(@Param("orderId") String orderId);

    List<Map<String, Object>> listOrderTimeline(@Param("orderId") String orderId);

    Map<String, Object> findDeliveryPhoto(@Param("orderId") String orderId, @Param("rider") String rider);

    Map<String, Object> findLatestOperationsConfig();

    List<Map<String, Object>> listPeakPeriods(@Param("configId") Object configId);

    List<Map<String, Object>> listWaitingOrders(@Param("waitingStatus") String waitingStatus);

    Long countWaitingOrders(@Param("waitingStatus") String waitingStatus);
}
