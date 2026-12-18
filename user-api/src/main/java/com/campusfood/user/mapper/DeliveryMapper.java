package com.campusfood.user.mapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 配送履约、位置共享与超时扫描的复杂查询与写入接口。 */
@Mapper
public interface DeliveryMapper {
    List<Map<String, Object>> findOrderForUserLocation(@Param("orderId") String orderId);

    List<Map<String, Object>> findDeliveryLocation(@Param("orderId") String orderId);

    Map<String, Object> findUserDeliveryPhoto(@Param("orderId") String orderId, @Param("userId") long userId);

    List<Long> findMerchantOrderOwner(@Param("orderId") String orderId, @Param("merchant") String merchant);

    List<Map<String, Object>> lockMerchantOrder(@Param("orderId") String orderId, @Param("merchant") String merchant);

    List<String> findOrderIdsByPickupToken(@Param("code") String code);

    List<Map<String, Object>> lockOrderForPickup(@Param("orderId") String orderId);

    List<Map<String, Object>> lockRiderOrder(@Param("orderId") String orderId, @Param("riderId") String riderId);

    int markDeliveringClearingOverdue(@Param("status") String status, @Param("rider") String rider,
                                      @Param("orderId") String orderId);

    int incrementDailyPickupSequence(@Param("merchantId") String merchantId,
                                     @Param("pickupDate") LocalDate pickupDate,
                                     @Param("fulfillmentType") String fulfillmentType);

    Long findDailyPickupSequence(@Param("merchantId") String merchantId,
                                 @Param("pickupDate") LocalDate pickupDate,
                                 @Param("fulfillmentType") String fulfillmentType);

    int upsertDeliveryLocation(@Param("orderId") String orderId,
                               @Param("latitude") double latitude,
                               @Param("longitude") double longitude,
                               @Param("accuracyM") double accuracyM,
                               @Param("riderName") String riderName,
                               @Param("capturedAt") long capturedAt);

    List<String> findOverdueAwaitingRiderOrderIds(@Param("now") long now, @Param("waitingStatus") String waitingStatus);
}
