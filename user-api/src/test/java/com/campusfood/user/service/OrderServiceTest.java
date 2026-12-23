package com.campusfood.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusfood.user.domain.OrderPricingRule;
import com.campusfood.user.domain.BusinessOrder;
import com.campusfood.user.domain.PaymentOrder;
import com.campusfood.user.domain.UserOrderDetail;
import com.campusfood.user.domain.dto.OrderSettlement;
import com.campusfood.user.mapper.OrderPricingMapper;
import com.campusfood.user.mapper.OrderPricingRuleMapper;
import com.campusfood.user.service.impl.OrderPricingServiceImpl;
import com.campusfood.user.mapper.BusinessOrderMapper;
import com.campusfood.user.mapper.OrderMapper;
import com.campusfood.user.mapper.PaymentOrderMapper;
import com.campusfood.user.mapper.RiderDeliveryProofMapper;
import com.campusfood.user.mapper.UserOrderDetailMapper;
import com.campusfood.user.mapper.UserOrderItemMapper;
import com.campusfood.user.mapper.UserProfileMapper;
import com.campusfood.user.service.impl.OrderServiceImpl;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

class OrderServiceTest {
    private UserProfileMapper userProfileMapper;
    private PaymentOrderMapper paymentOrderMapper;
    private BusinessOrderMapper businessOrderMapper;
    private UserOrderDetailMapper orderDetailMapper;
    private UserOrderItemMapper orderItemMapper;
    private RiderDeliveryProofMapper deliveryProofMapper;
    private OrderMapper orderDao;
    private IOrderPricingService orderPricing;
    private final OrderPricingMapper prices = mock(OrderPricingMapper.class);
    private final OrderPricingRuleMapper snapshots = mock(OrderPricingRuleMapper.class);
    private IAddressService addresses;
    private final DeliveryHours deliveryHours = mock(DeliveryHours.class);
    private final Map<String, Long> minimums = new HashMap<>();

    private Map<String, Object> price(String id, String mode, int value, int additionalFee) {
        return Map.ofEntries(Map.entry("id", id), Map.entry("source", "MERCHANT"),
            Map.entry("version", 2), Map.entry("default_version", 1),
            Map.entry("fee_mode", mode), Map.entry("fee_value", value),
            Map.entry("additional_merchant_fee_cents", additionalFee),
            Map.entry("food_mode", "PERCENTAGE"), Map.entry("food_value", 1000),
            Map.entry("delivery_mode", "PERCENTAGE"), Map.entry("delivery_value", 2000),
            Map.entry("merchant_settlement_wait_minutes", 1440), Map.entry("rider_settlement_wait_minutes", 1440));
    }

    @BeforeEach
    void setUp() {
        userProfileMapper = mock(UserProfileMapper.class);
        paymentOrderMapper = mock(PaymentOrderMapper.class);
        businessOrderMapper = mock(BusinessOrderMapper.class);
        orderDetailMapper = mock(UserOrderDetailMapper.class);
        orderItemMapper = mock(UserOrderItemMapper.class);
        deliveryProofMapper = mock(RiderDeliveryProofMapper.class);
        orderDao = mock(OrderMapper.class);
        orderPricing = new OrderPricingServiceImpl(prices, snapshots);
        addresses = mock(IAddressService.class);
        when(deliveryHours.isOpen()).thenReturn(true);
        when(addresses.require(8L, "ADDR-1")).thenReturn(Map.of(
            "name", "林同学", "phone", "13800000000", "building", "5号宿舍楼", "room", "302寝室", "latitude", new BigDecimal("41.8"), "longitude", new BigDecimal("123.4")));
        when(paymentOrderMapper.lockByUserAndRequestKey(anyLong(), anyString())).thenReturn(List.of());
        when(prices.findCurrentByMerchants(any())).thenReturn(List.of(
            price("M03", "FIXED", 400, 100), price("M04", "PERCENTAGE", 1250, 100)));
        when(orderDao.reserveProductStock(anyString(), anyInt())).thenReturn(1);
        when(orderDao.lockProductForCheckout(anyString())).thenAnswer(invocation -> {
            String productId = invocation.getArgument(0, String.class);
            boolean secondMerchant = productId.equals("P2");
            Map<String, Object> row = new HashMap<>();
            row.put("id", productId);
            row.put("merchant_id", secondMerchant ? "M04" : "M03");
            row.put("merchant_name", secondMerchant ? "禾风面馆" : "巷口小碗饭");
            row.put("product_name", secondMerchant ? "招牌牛肉拌面" : "香煎鸡腿饭");
            row.put("description", "演示描述");
            row.put("price_cents", secondMerchant ? 1600L : 2000L);
            row.put("stock", 20);
            row.put("reserved", 0);
            row.put("business_status", "STORE_OPEN");
            row.put("minimum_order_cents", minimums.getOrDefault(productId, 0L));
            row.put("order_code", secondMerchant ? 36L : 10L);
            row.put("address", "商户取餐地点");
            return List.of(row);
        });
    }

    @Test
    void closedDeliveryRejectsNewOrdersBeforeStockOrPayment() {
        when(deliveryHours.isOpen()).thenReturn(false);
        var error = assertThrows(ResponseStatusException.class, () -> checkout(
                List.of(Map.of("productId", "P1", "quantity", 1)), "closed_key_001"));
        assertEquals(409, error.getStatusCode().value());
        assertTrue(error.getReason().contains("已休息"));
        verify(paymentOrderMapper, never()).insert(any(PaymentOrder.class));
        verify(orderDao, never()).reserveProductStock(anyString(), anyInt());
    }

    @Test
    void singleStoreCheckoutCreatesOneIndependentOrderAndOneFee() {
        minimums.put("P1", 2000L);
        Map<String, Object> response = checkout(List.of(Map.of("productId", "P1", "quantity", 1)), "single_key_001");

        assertEquals(2000L, response.get("foodCents"));
        assertEquals(400L, response.get("deliveryFeeCents"));
        assertEquals(2400L, response.get("totalCents"));
        assertEquals(1, response.get("merchantCount"));
        assertEquals(1, ((List<?>) response.get("merchantOrders")).size());
    }

    @Test
    void checkoutRejectsWhenOneMerchantOnlyMeetsMinimumWithDeliveryOrAnotherMerchant() {
        minimums.put("P2", 1800L);
        var error = assertThrows(ResponseStatusException.class, () -> checkout(List.of(
            Map.of("productId", "P1", "quantity", 1), Map.of("productId", "P2", "quantity", 1)), "minimum_key_001"));

        assertEquals(409, error.getStatusCode().value());
        assertTrue(error.getReason().contains("禾风面馆"));
        assertTrue(error.getReason().contains("¥18.00"));
        verify(paymentOrderMapper, never()).insert(any(PaymentOrder.class));
        verify(orderDao, never()).reserveProductStock(anyString(), anyInt());
    }

    @Test
    void multiStoreCheckoutCreatesOneMerchantOrderAndFeePerStore() {
        Map<String, Object> response = checkout(List.of(
            Map.of("productId", "P1", "quantity", 1), Map.of("productId", "P2", "quantity", 1)), "multi_key_001");

        assertEquals(3600L, response.get("foodCents"));
        assertEquals(500L, response.get("deliveryFeeCents"));
        assertEquals(4100L, response.get("totalCents"));
        assertEquals(2, response.get("merchantCount"));
        assertEquals(2, ((List<?>) response.get("merchantOrders")).size());
    }

    @Test
    void checkoutUsesCartOrderAndLocksActualFeesWithMerchantCommissions() {
        var response = checkout(List.of(Map.of("productId", "P2", "quantity", 2),
            Map.of("productId", "P1", "quantity", 1), Map.of("productId", "P3", "quantity", 1)), "multi_key_002");
        assertEquals(500L, response.get("deliveryFeeCents"));
        var orders = ArgumentCaptor.forClass(BusinessOrder.class);
        verify(businessOrderMapper, times(2)).insert(orders.capture());
        assertEquals(List.of(400L, 100L), orders.getAllValues().stream().map(BusinessOrder::getDeliveryCents).toList());
        var rules = ArgumentCaptor.forClass(OrderPricingRule.class);
        verify(snapshots, times(2)).insert(rules.capture());
        assertEquals("PERCENTAGE", rules.getAllValues().getFirst().getFeeMode());
        assertEquals("FIXED", rules.getValue().getFeeMode());
        assertEquals(100, rules.getValue().getFeeValue());
        assertEquals(2000, rules.getValue().getDeliveryValue());
        var applied = orderPricing.forCheckout(List.of("M04", "M03")).get("M03");
        var settlement = new OrderSettlement(applied, 4000, 0, 100, 4100, 0, 0, null);
        assertEquals(20, settlement.deliveryCommission());
        assertEquals(80, settlement.riderDue());
        assertEquals(400, orderPricing.current(List.of("M03")).get("M03").rules().fee().value());
    }

    @Test
    void freeFirstMerchantStillChargesEachAdditionalMerchantOnce() {
        when(prices.findCurrentByMerchants(any())).thenReturn(List.of(
            price("C", "FIXED", 700, 100), price("B", "FIXED", 300, 100), price("A", "FIXED", 0, 100)));
        var rules = orderPricing.forCheckout(List.of("A", "B", "C"));
        assertEquals(200, rules.values().stream().mapToLong(p -> p.rules().fee().calculate(2000)).sum());
        when(prices.findCurrentByMerchants(any())).thenReturn(List.of(
            price("M03", "FIXED", 300, 0), price("M04", "FIXED", 500, 0)));
        var response = checkout(List.of(Map.of("productId", "P1", "quantity", 1),
            Map.of("productId", "P2", "quantity", 1)), "zero_fee_key");
        assertEquals(300L, response.get("deliveryFeeCents"));
    }

    @Test
    void checkoutRetriesOrderIdCollisionWithoutReservingStockAgain() {
        when(businessOrderMapper.insert(any(BusinessOrder.class)))
            .thenThrow(new DuplicateKeyException("duplicate order id"))
            .thenReturn(1);
        ZoneId zone = ZoneId.of("Asia/Shanghai");
        LocalDateTime before = LocalDateTime.now(zone).withNano(0);

        Map<String, Object> response = checkout(List.of(Map.of("productId", "P1", "quantity", 1)), "collision_key_001");

        Map<?, ?> order = (Map<?, ?>) ((List<?>) response.get("merchantOrders")).getFirst();
        String id = (String) order.get("id");
        assertTrue(id.matches("[0-9]{12}A[0-9]{4}"));
        LocalDateTime issuedAt = LocalDateTime.parse(id.substring(0, 12), DateTimeFormatter.ofPattern("uuMMddHHmmss"));
        assertTrue(!issuedAt.isBefore(before) && !issuedAt.isAfter(LocalDateTime.now(zone)));
        verify(businessOrderMapper, times(2)).insert(any(BusinessOrder.class));
        verify(orderDao).reserveProductStock("P1", 1);
        verify(orderDetailMapper).insert(any(UserOrderDetail.class));
    }

    @Test
    void checkoutCopiesSelectedCoordinatesIntoOrderSnapshot() {
        checkout(List.of(Map.of("productId", "P1", "quantity", 1)), "coordinates_key_001");
        var captor = ArgumentCaptor.forClass(UserOrderDetail.class);
        verify(orderDetailMapper).insert(captor.capture());
        assertEquals(new BigDecimal("41.8"), captor.getValue().getDestinationLatitude());
        assertEquals(new BigDecimal("123.4"), captor.getValue().getDestinationLongitude());
    }

    @Test
    void oldAddressWithoutCoordinatesCannotCreateNewOrdersOrReserveStock() {
        when(addresses.require(8L, "ADDR-1")).thenReturn(Map.of(
                "name", "同学", "building", "旧楼栋", "room", "101"));
        var error = assertThrows(ResponseStatusException.class, () -> checkout(
                List.of(Map.of("productId", "P1", "quantity", 1)), "coordinates_key_002"));
        assertEquals(400, error.getStatusCode().value());
        verify(paymentOrderMapper, never()).insert(any(PaymentOrder.class));
        verify(orderDao, never()).reserveProductStock(anyString(), anyInt());
    }

    @Test
    void pickupSkipsAddressFeeAndDeliveryMinimumButSnapshotsMerchantCommission() {
        when(deliveryHours.isOpen()).thenReturn(false);
        minimums.put("P1", 3000L);
        var response = service().checkout(8L, Map.of("fulfillmentType", "pickup", "requestKey", "pickup_key_001",
                "items", List.of(Map.of("productId", "P1", "quantity", 1))));
        assertEquals(2000L, response.get("totalCents"));
        assertEquals(0L, response.get("deliveryFeeCents"));
        verify(addresses, never()).require(anyLong(), anyString());
        var captor = ArgumentCaptor.forClass(UserOrderDetail.class);
        verify(orderDetailMapper).insert(captor.capture());
        UserOrderDetail detail = captor.getValue();
        assertNull(detail.getAddressId());
        assertEquals(new BigDecimal("10.00"), detail.getFoodRateSnapshot());
        verify(snapshots).insert(any(OrderPricingRule.class));
        assertNull(detail.getDestinationLatitude());
        assertNull(detail.getDestinationLongitude());
        assertEquals("商户取餐地点", detail.getPickupAddress());
    }

    @Test
    void pickupRejectsMixedStoresBeforeReservingStock() {
        var error = assertThrows(ResponseStatusException.class, () -> service().checkout(8L, Map.of(
                "fulfillmentType", "pickup", "requestKey", "pickup_key_002",
                "items", List.of(Map.of("productId", "P1", "quantity", 1), Map.of("productId", "P2", "quantity", 1)))));
        assertEquals(400, error.getStatusCode().value());
        verify(paymentOrderMapper, never()).insert(any(PaymentOrder.class));
        verify(orderDao, never()).reserveProductStock(anyString(), anyInt());
    }

    @Test
    void checkoutPersistsOrderRemarkAndTablewareSnapshot() {
        service().checkout(8L, Map.of(
                "addressId", "ADDR-1",
                "requestKey", "remark_key_001",
                "remark", "微辣，不要香菜，放门口",
                "tableware", "无需餐具",
                "items", List.of(Map.of("productId", "P1", "quantity", 1))));
        var captor = ArgumentCaptor.forClass(UserOrderDetail.class);
        verify(orderDetailMapper).insert(captor.capture());
        assertEquals("微辣，不要香菜，放门口", captor.getValue().getOrderRemark());
        assertEquals("无需餐具", captor.getValue().getTablewareNote());
    }

    private Map<String, Object> checkout(List<Map<String, Object>> items, String requestKey) {
        return service().checkout(8L, Map.of("addressId", "ADDR-1", "requestKey", requestKey, "items", items));
    }

    private IOrderService service() {
        OrderServiceImpl service = new OrderServiceImpl(userProfileMapper, paymentOrderMapper, businessOrderMapper,
                orderDetailMapper, orderItemMapper, deliveryProofMapper, orderDao, orderPricing, addresses, deliveryHours);
        ReflectionTestUtils.setField(service, "paymentMode", "mock");
        ReflectionTestUtils.setField(service, "unpaidTimeoutMinutes", 30);
        return service;
    }
}
