package com.campusfood.user.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 下单、订单列表、详情查询及商品库存原子更新接口。 */
@Mapper
public interface OrderMapper {
    List<Map<String, Object>> listCheckoutMerchantOrders(@Param("paymentId") String paymentId);

    List<Map<String, Object>> listPaymentMerchantOrders(@Param("paymentId") String paymentId);

    List<Map<String, Object>> listOrderPageRows(@Param("userId") long userId,
                                                @Param("filter") String filter,
                                                @Param("limit") int limit,
                                                @Param("offset") long offset);

    List<Map<String, Object>> findOrderDetail(@Param("userId") long userId, @Param("orderId") String orderId);

    List<Map<String, Object>> listOrderDetailItems(@Param("orderId") String orderId);

    List<Map<String, Object>> listOrderDetailAftersales(@Param("orderId") String orderId);

    List<String> findExpiredUnpaidPaymentIds();

    List<Map<String, Object>> lockProductForCheckout(@Param("productId") String productId);

    int reserveProductStock(@Param("productId") String productId, @Param("quantity") int quantity);

    int deductPaidProductStock(@Param("productId") String productId, @Param("quantity") int quantity);

    int releaseProductReservation(@Param("productId") String productId, @Param("quantity") int quantity);
}
