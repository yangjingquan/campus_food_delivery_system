package com.campusfood.rider.service.impl;

import com.campusfood.domain.BusinessStates.Fulfillment;
import com.campusfood.rider.common.utils.Inputs;
import com.campusfood.rider.domain.vo.DeliveryPhotoVo;
import com.campusfood.rider.mapper.RiderOrderMapper;
import com.campusfood.rider.service.IRiderOrderService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RiderOrderServiceImpl implements IRiderOrderService {
    private static final String WAITING = Fulfillment.AWAITING_RIDER.name();

    private final RiderOrderMapper orderMapper;

    public RiderOrderServiceImpl(RiderOrderMapper orderMapper) {
        this.orderMapper = orderMapper;
    }

    @Override
    public List<Map<String, Object>> list(String rider, String scope, int offset) {
        switch (scope) {
            case "active", "history", "income" -> {
            }
            default -> throw Inputs.invalid("查询类型无效");
        }
        return orderMapper.listOwnedOrders(
                rider,
                scope,
                "active".equals(scope) ? Integer.MAX_VALUE : 30,
                Math.max(0, offset));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> detail(String rider, String id) {
        var rows = orderMapper.findOwnedOrder(rider, id);
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "配送订单不存在");
        }
        var order = rows.getFirst();
        // 配送期间提供联系信息，送达后仅返回脱敏的订单联系人。
        if (Fulfillment.DELIVERING.is(order.get("status"))) {
            var contact = orderMapper.findActiveContact(id);
            if (contact != null) {
                order.putAll(contact);
            }
        } else if (Fulfillment.COMPLETED.is(order.get("status"))) {
            var contacts = orderMapper.findCompletedContact(id, rider);
            contacts.stream().findFirst().ifPresent(row -> {
                Object rawAvailable = row.get("deliveryPhotoAvailable");
                boolean deliveryPhotoAvailable = rawAvailable instanceof Boolean value
                        ? value
                        : rawAvailable instanceof Number number && number.intValue() != 0;
                order.put("maskedReceiver", maskReceiver((String) row.get("receiver_name")));
                order.put("maskedPhone", maskPhone((String) row.get("phone")));
                order.put("deliveryPhotoAvailable", deliveryPhotoAvailable);
            });
        }
        order.put("products", orderMapper.listOrderProducts(id));
        order.put("refunds", orderMapper.listOrderRefunds(id));
        order.put("timeline", orderMapper.listOrderTimeline(id));
        return order;
    }

    @Override
    public DeliveryPhotoVo deliveryPhoto(String rider, String id) {
        var row = orderMapper.findDeliveryPhoto(id, rider);
        if (row == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "送达照片不存在");
        }
        return new DeliveryPhotoVo((byte[]) row.get("photo_data"), (String) row.get("media_type"));
    }

    static String maskReceiver(String name) {
        if (name == null || name.isBlank()) return "";
        int[] points = name.strip().codePoints().toArray();
        if (points.length == 1) return "*";
        String first = new String(points, 0, 1);
        if (points.length == 2) return first + "*";
        return first + "*".repeat(points.length - 2) + new String(points, points.length - 1, 1);
    }

    static String maskPhone(String phone) {
        if (phone == null || !phone.strip().matches("[0-9]{11}")) return "";
        String number = phone.strip();
        return number.substring(0, 3) + "****" + number.substring(7);
    }

    @Override
    public Map<String, Object> batches() {
        var config = orderMapper.findLatestOperationsConfig();
        config.put("peakPeriods", orderMapper.listPeakPeriods(config.remove("id")));
        // 未领取列表只显示领餐所需信息，隐藏寝室、用户身份和二维码凭据。
        var waiting = orderMapper.listWaitingOrders(WAITING);
        Long count = orderMapper.countWaitingOrders(WAITING);
        return Map.of("waiting", waiting, "count", count, "config", config, "serverTime", System.currentTimeMillis());
    }
}
