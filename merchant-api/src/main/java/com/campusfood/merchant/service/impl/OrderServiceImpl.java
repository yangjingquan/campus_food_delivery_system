package com.campusfood.merchant.service.impl;

import com.campusfood.domain.BusinessStates.Fulfillment;
import com.campusfood.merchant.common.utils.Inputs;
import com.campusfood.merchant.common.utils.ReceiptFormatter;
import com.campusfood.merchant.common.utils.TicketQr;
import com.campusfood.merchant.domain.vo.PhotoVo;
import com.campusfood.merchant.mapper.OrderMapper;
import com.campusfood.merchant.service.IOrderService;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderServiceImpl implements IOrderService {
    private static final int ORDER_PAGE_SIZE = 10;

    private final OrderMapper orderMapper;
    private final SecureRandom random = new SecureRandom();

    public OrderServiceImpl(OrderMapper orderMapper) {
        this.orderMapper = orderMapper;
    }

    @Override
    public Map<String, Object> list(String merchant, String status, String keyword, int page) {
        if (!status.isEmpty()) {
            try {
                status = Fulfillment.valueOf(status).name();
            } catch (IllegalArgumentException e) {
                throw Inputs.invalid("履约状态无效");
            }
        }
        String term = "%" + keyword.trim() + "%";
        long offset = (long) Math.max(0, page) * ORDER_PAGE_SIZE;
        var rows = orderMapper.listOrders(merchant, status, term, ORDER_PAGE_SIZE + 1, offset);
        var counts = orderMapper.countOrderBadges(System.currentTimeMillis(), merchant);
        // 批量读取当页明细，避免接单列表依赖长度受限的订单摘要。
        var visible = rows.stream().limit(ORDER_PAGE_SIZE).map(LinkedHashMap::new).toList();
        if (!visible.isEmpty()) {
            var ids = visible.stream().map(row -> row.get("id").toString()).toList();
            var lines = orderMapper.listPageItems(ids).stream()
                    .collect(java.util.stream.Collectors.groupingBy(line -> line.get("orderId")));
            visible.forEach(row -> row.put("lines", lines.getOrDefault(row.get("id"), List.of())));
        }
        return Map.of("rows", visible,
                "hasMore", rows.size() > ORDER_PAGE_SIZE, "counts", counts);
    }

    @Override
    public Map<String, Object> detail(String merchant, String id) {
        var result = new LinkedHashMap<>(owned(merchant, id));
        result.put("delivery", orderMapper.findOrderDelivery(id));
        result.put("lines", orderMapper.listOrderItems(id));
        result.put("aftersales", orderMapper.listOrderAftersales(merchant, id));
        result.put("events", orderMapper.listOrderEvents(id));
        return result;
    }

    @Override
    public List<Map<String, Object>> aftersales(String merchant, int page) {
        int offset = Math.min(100_000, Math.max(0, page)) * 30;
        return orderMapper.listMerchantAftersales(merchant, offset);
    }

    @Override
    public PhotoVo aftersalePhoto(String merchant, String refundId) {
        return orderMapper.findAftersalePhoto(refundId, merchant).stream().findFirst()
                .map(row -> new PhotoVo((byte[]) row.get("photo_data"), (String) row.get("media_type")))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "售后凭证图片不存在"));
    }

    @Override
    @Transactional
    public Map<String, Object> ticket(String merchant, String id) {
        Map<String, Object> order = owned(merchant, id);
        if (!Boolean.TRUE.equals(order.get("accepted")) || Fulfillment.CLOSED.is(order.get("status"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "接单后且订单未关闭时可查看小票");
        }
        var ticket = receipt(merchant, id);
        if (!"pickup".equals(order.get("fulfillmentType"))) {
            byte[] bytes = new byte[16];
            random.nextBytes(bytes);
            String candidate = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            // 外卖补打复用原骑手领取码。自取单没有骑手领取码。
            orderMapper.ensurePickupTicket(id, candidate);
            String code = orderMapper.findPickupTicketToken(id);
            ticket.put("code", code);
            ticket.put("qrImage", TicketQr.image(code));
            ticket.put("orderQrImage", TicketQr.image(id));
        }
        ticket.put("createdTime", ReceiptFormatter.time(ticket.remove("createdAt")));
        return ticket;
    }

    @Override
    public Map<String, Object> receipt(String merchant, String id) {
        Map<String, Object> order = owned(merchant, id);
        if (!Boolean.TRUE.equals(order.get("accepted")) || Fulfillment.CLOSED.is(order.get("status"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "接单后且订单未关闭时可打印小票");
        }
        var ticket = new LinkedHashMap<>(order);
        ticket.putAll(orderMapper.findReceiptHeader(id, merchant));
        ticket.put("maskedReceiverName", ReceiptFormatter.maskName((String) ticket.remove("receiverName")));
        ticket.put("maskedPhone", ReceiptFormatter.maskPhone((String) ticket.remove("phone")));
        ticket.put("lines", orderMapper.listOrderItems(id));
        return ticket;
    }

    private Map<String, Object> owned(String merchant, String id) {
        return orderMapper.findOwnedOrder(merchant, id).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "订单不存在"));
    }
}
