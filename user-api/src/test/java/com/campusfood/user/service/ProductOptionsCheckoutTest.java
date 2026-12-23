package com.campusfood.user.service;

import com.campusfood.domain.PricingRules;
import com.campusfood.domain.ProductOptions;
import com.campusfood.user.domain.PaymentOrder;
import com.campusfood.user.domain.UserOrderItem;
import com.campusfood.user.domain.dto.PricingApplied;
import com.campusfood.user.domain.dto.OrderSettlement;
import com.campusfood.user.mapper.*;
import com.campusfood.user.service.impl.OrderServiceImpl;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductOptionsCheckoutTest {
    private final IAddressService addresses = mock(IAddressService.class);
    private final OrderMapper orders = mock(OrderMapper.class);
    private final UserOrderItemMapper lines = mock(UserOrderItemMapper.class);
    private final PaymentOrderMapper payments = mock(PaymentOrderMapper.class);
    private final IOrderPricingService pricing = mock(IOrderPricingService.class);
    private final DeliveryHours deliveryHours = mock(DeliveryHours.class);
    private final OrderServiceImpl service = new OrderServiceImpl(mock(UserProfileMapper.class), payments,
            mock(BusinessOrderMapper.class), mock(UserOrderDetailMapper.class), lines, mock(RiderDeliveryProofMapper.class),
            orders, pricing, addresses, deliveryHours);
    private List<ProductOptions.Group> groups;

    private Map<String, Object> option(String name, int extra, boolean preferred, boolean soldOut) {
        return Map.of("name", name, "extraCents", extra, "preferred", preferred, "soldOut", soldOut);
    }

    @BeforeEach
    void setup() {
        when(deliveryHours.isOpen()).thenReturn(true);
        ReflectionTestUtils.setField(service, "paymentMode", "mock");
        ReflectionTestUtils.setField(service, "unpaidTimeoutMinutes", 30);
        var rules = new PricingRules(PricingRules.fixed(400), PricingRules.percentage(BigDecimal.TEN), PricingRules.fixed(80));
        when(pricing.forCheckout(any())).thenReturn(Map.of("M", new PricingApplied("DEFAULT", 1, 1, rules, 1440, 1440)));
        var config = ProductOptions.save(List.of(
                Map.of("name", "规格", "multiple", false, "options", List.of(option("经典", 0, true, false), option("全菜", 100, false, false))),
                Map.of("name", "口味", "multiple", false, "options", List.of(option("清汤", 0, true, false), option("微辣", 0, false, false))),
                Map.of("name", "炸串", "multiple", true, "options", List.of(option("酥肉", 500, false, false),
                        option("菜卷", 200, false, false), option("鸡架", 500, false, true)))), null);
        groups = ProductOptions.read(config);
        when(orders.lockProductForCheckout("P")).thenReturn(List.of(Map.ofEntries(
                Map.entry("id", "P"), Map.entry("merchant_id", "M"), Map.entry("merchant_name", "餐厅"),
                Map.entry("product_name", "麻辣烫"), Map.entry("price_cents", 1400), Map.entry("box_fee_cents", 100), Map.entry("stock", 5),
                Map.entry("reserved", 1), Map.entry("business_status", "STORE_OPEN"), Map.entry("minimum_order_cents", 0),
                Map.entry("order_code", 10), Map.entry("option_groups", config))));
        when(orders.reserveProductStock(anyString(), anyInt())).thenReturn(1);
    }

    private Map<String, Object> pick(int groupIndex, int index) {
        var group = groups.get(groupIndex);
        var option = group.options().get(index);
        return Map.of("group", group.name(), "id", option.id(), "name", option.name(), "extraCents", option.extraCents());
    }

    private Map<String, Object> item(int quantity, int expected, List<?> choices) {
        return Map.of("productId", "P", "quantity", quantity, "expectedUnitCents", expected, "choices", choices);
    }

    private Map<String, Object> checkout(List<?> items) {
        return service.checkout(8L, Map.of("fulfillmentType", "pickup", "items", items, "requestKey", "option-test-0001"));
    }

    @Test
    void combinesUnorderedChoicesAndReservesSharedStockOnce() {
        var result = checkout(List.of(
                item(1, 2200, List.of(pick(0,1), pick(1,1), pick(2,0), pick(2,1))),
                item(1, 2200, List.of(pick(2,1), pick(2,0), pick(1,1), pick(0,1))),
                item(1, 1400, List.of(pick(0,0), pick(1,0))),
                item(1, 1400, List.of(pick(0,0), pick(1,1)))));
        assertEquals(7200L, result.get("totalCents"));
        assertEquals(0L, result.get("boxFeeCents"));
        verify(orders).lockProductForCheckout("P");
        verify(orders).reserveProductStock("P", 4);
        var captor = ArgumentCaptor.forClass(UserOrderItem.class);
        verify(lines, times(3)).insert(captor.capture());
        var first = captor.getAllValues().getFirst();
        assertEquals(1400L, first.getBasePriceCents());
        assertEquals(0L, first.getBoxFeeCents());
        assertEquals(4400L, first.getAmountCents());
        assertEquals("规格：全菜(+¥1.00) · 口味：微辣 · 炸串：酥肉(+¥5.00)、菜卷(+¥2.00)", first.getOptionText());
    }

    @Test
    void rejectsInvalidSelectionsAndStaleQuotesBeforePayment() {
        var classic = pick(0,0);
        var soup = pick(1,0);
        var other = Map.of("id", "other", "name", "未知", "group", "炸串", "extraCents", 0);
        for (var invalid : List.of(List.of(classic), List.of(classic, classic, soup),
                List.of(classic, pick(0,1), soup), List.of(classic, soup, pick(2,2)),
                List.of(classic, soup, other), List.of(classic, soup, pick(2,0), pick(2,0)))) {
            assertThrows(ResponseStatusException.class, () -> checkout(List.of(item(1, 1400, invalid))));
        }
        assertThrows(ResponseStatusException.class, () -> checkout(List.of(item(1, 1399, List.of(classic, soup)))));
        assertThrows(ResponseStatusException.class, () -> checkout(List.of(Map.of("productId", "P", "quantity", 1))));
        verify(payments, never()).insert(any(PaymentOrder.class));
        verify(orders, never()).reserveProductStock(anyString(), anyInt());
    }

    @Test
    void sharedStockAndLimitApplyAcrossFlavors() {
        for (int quantity : List.of(3, 50)) {
            assertThrows(ResponseStatusException.class, () -> checkout(List.of(
                    item(quantity, 1400, List.of(pick(0,0), pick(1,0))),
                    item(quantity, 1400, List.of(pick(0,0), pick(1,1))))));
        }
        verify(orders, never()).reserveProductStock(anyString(), anyInt());
    }

    @Test
    void chargesOnlyPerServingAndRejectsStaleDeliveryTotals() {
        when(addresses.require(8L, "A")).thenReturn(Map.of("latitude", 30, "longitude", 120));
        var items = List.of(item(2, 2200, List.of(pick(0,1), pick(1,1), pick(2,0), pick(2,1))));
        assertThrows(ResponseStatusException.class, () -> service.checkout(8L, Map.of(
                "addressId", "A", "items", items, "requestKey", "old-quote", "expectedTotalCents", 4800)));
        verify(payments, never()).insert(any(PaymentOrder.class));
        var result = service.checkout(8L, Map.of("addressId", "A", "items", items,
                "requestKey", "new-quote", "expectedTotalCents", 5000));
        assertEquals(4400L, result.get("foodCents"));
        assertEquals(200L, result.get("boxFeeCents"));
        assertEquals(400L, result.get("deliveryFeeCents"));
        assertEquals(5000L, result.get("totalCents"));
        var captor = ArgumentCaptor.forClass(UserOrderItem.class);
        verify(lines).insert(captor.capture());
        assertEquals(100L, captor.getValue().getBoxFeeCents());
    }

    @Test
    void settlementKeepsBoxesOutOfCommissionAndDeliveryRefunds() {
        var applied = pricing.forCheckout(List.of("M")).get("M");
        var partial = new OrderSettlement(applied, 4400, 200, 400, 5000, 1400, 1000, null);
        assertEquals(340, partial.foodCommission());
        assertEquals(3260, partial.merchantDue());
        assertEquals(400, partial.deliveryRefunded());
        var full = new OrderSettlement(applied, 4400, 200, 400, 5000, 5000, 4400, null);
        assertEquals(0, full.merchantDue());
        assertEquals(400, full.deliveryRefunded());
        assertEquals(0, full.deliveryBase());
    }

    @Test
    void rejectsBadConfigAndForeignIds() {
        for (var choices : List.of(List.of(option("清汤", 0, false, false)), List.of(option("清汤", -1, true, false)),
                List.of(option("清汤", 0, true, false), option("清汤", 0, false, false)),
                List.of(Map.of("id", "another-product", "name", "清汤", "preferred", true, "extraCents", 0, "soldOut", false)))) {
            assertThrows(IllegalArgumentException.class, () -> ProductOptions.save(List.of(
                    Map.of("name", "口味", "multiple", false, "options", choices)), null));
        }
    }
}
