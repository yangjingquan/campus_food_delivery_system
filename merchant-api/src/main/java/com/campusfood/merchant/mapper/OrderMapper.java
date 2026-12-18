package com.campusfood.merchant.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 商户订单、售后与小票数据访问接口。 */
@Mapper
public interface OrderMapper {
    List<Map<String, Object>> listOrders(@Param("merchantId") String merchantId, @Param("status") String status,
            @Param("term") String term, @Param("limit") int limit, @Param("offset") long offset);

    Map<String, Object> countOrderBadges(@Param("now") long now, @Param("merchantId") String merchantId);

    List<Map<String, Object>> findOwnedOrder(@Param("merchantId") String merchantId, @Param("orderId") String orderId);

    Map<String, Object> findOrderDelivery(@Param("orderId") String orderId);

    List<Map<String, Object>> listPageItems(@Param("ids") List<String> ids);

    List<Map<String, Object>> listOrderItems(@Param("orderId") String orderId);

    List<Map<String, Object>> listOrderAftersales(@Param("merchantId") String merchantId,
            @Param("orderId") String orderId);

    List<Map<String, Object>> listOrderEvents(@Param("orderId") String orderId);

    List<Map<String, Object>> listMerchantAftersales(@Param("merchantId") String merchantId,
            @Param("offset") int offset);

    List<Map<String, Object>> findAftersalePhoto(@Param("refundId") String refundId,
            @Param("merchantId") String merchantId);

    int ensurePickupTicket(@Param("orderId") String orderId, @Param("token") String token);

    String findPickupTicketToken(@Param("orderId") String orderId);

    Map<String, Object> findReceiptHeader(@Param("orderId") String orderId, @Param("merchantId") String merchantId);
}
