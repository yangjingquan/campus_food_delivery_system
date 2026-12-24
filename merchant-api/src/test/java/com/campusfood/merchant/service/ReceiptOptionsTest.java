package com.campusfood.merchant.service;

import com.campusfood.merchant.common.utils.ReceiptFormatter;
import com.campusfood.merchant.mapper.OrderMapper;
import com.campusfood.merchant.service.impl.OrderServiceImpl;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReceiptOptionsTest {
    private final OrderMapper mapper = mock(OrderMapper.class);
    private final OrderServiceImpl orders = new OrderServiceImpl(mapper);
    private final ReceiptFormatter formatter = new ReceiptFormatter();

    private String print(String mode, String remark, String options) {
        when(mapper.findOwnedOrder("M", "O")).thenReturn(List.of(Map.of(
                "id", "O", "accepted", true, "status", "PREPARING_FOOD", "fulfillmentType", mode,
                "remark", remark, "deliveryCents", 0, "paidCents", 3600)));
        when(mapper.findReceiptHeader("O", "M")).thenReturn(Map.of(
                "merchantName", "校园餐厅", "address", "东门", "createdAt", new Timestamp(0)));
        when(mapper.listOrderItems("O")).thenReturn(List.of(
                Map.of("name", "麻辣烫", "quantity", 1, "priceCents", 2200, "amountCents", 2200, "optionText", options),
                Map.of("name", "麻辣烫", "quantity", 1, "priceCents", 1400, "amountCents", 1400, "optionText", "口味：清汤")));
        return formatter.format(orders.receipt("M", "O"));
    }

    @Test
    void optionsStayWithEachDishAndRemarkPrintsOnceOnDeliveryAndPickup() {
        for (String mode : List.of("delivery", "pickup")) {
            String content = print(mode, "少放香菜", "规格：全菜(+¥1.00) · 口味：微辣 · 炸串：炸小酥肉(+¥5.00)、炸菜卷(+¥2.00)");
            assertTrue(content.contains("22.00<BR>  规格：全菜(+1.00元)<BR>  口味：微辣<BR>"
                    + "  炸串：炸小酥肉(+5.00元)<BR>  炸菜卷(+2.00元)<BR>麻辣烫"), content);
            assertTrue(content.contains("14.00<BR>  口味：清汤<BR>"));
            assertTrue(content.contains("<B>备注：少放香菜</B><BR>下单时间"));
            assertEquals(content.indexOf("备注："), content.lastIndexOf("备注："));
            assertEquals(content, formatter.format(orders.receipt("M", "O")));
        }
    }

    @Test
    void wrapsLongRemarksSafelyAndSkipsEmptyFields() {
        String remark = "不要香菜".repeat(12) + "<CUT>";
        String content = print("delivery", remark, "口味：微辣<BR>");
        assertFalse(content.contains("<CUT>"));
        assertTrue(content.contains("口味：微辣＜BR＞"));
        String note = content.substring(content.indexOf("<B>备注："), content.indexOf("下单时间"));
        assertTrue(note.contains("</B><BR><B>"));
        assertEquals("备注：" + ReceiptFormatter.text(remark), note.replace("<B>", "").replace("</B><BR>", ""));
        assertFalse(print("pickup", "  ", "").contains("备注："));
        assertThrows(ResponseStatusException.class, () -> print("pickup", "无需餐具", "配菜".repeat(1200)));
    }
}
