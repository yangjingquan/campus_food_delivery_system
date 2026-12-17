package com.campusfood.user.service;

import com.campusfood.domain.BusinessStates.Fulfillment;
import com.campusfood.domain.BusinessStates.Intervention;
import com.campusfood.user.dao.BusinessOrderMapper;
import com.campusfood.user.dao.CatalogDao;
import com.campusfood.user.dao.DeliveryDao;
import com.campusfood.user.dao.OperationsConfigMapper;
import com.campusfood.user.dao.UserOrderDetailMapper;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class DeliveryBatches {
    private static final ZoneId CAMPUS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final String WAITING = Fulfillment.AWAITING_RIDER.name();
    private final OperationsConfigMapper operationsConfigMapper;
    private final CatalogDao catalogDao;
    private final UserOrderDetailMapper orderDetailMapper;
    private final DeliveryDao deliveryDao;
    private final BusinessOrderMapper businessOrderMapper;

    public DeliveryBatches(OperationsConfigMapper operationsConfigMapper, CatalogDao catalogDao,
            UserOrderDetailMapper orderDetailMapper, DeliveryDao deliveryDao,
            BusinessOrderMapper businessOrderMapper) {
        this.operationsConfigMapper = operationsConfigMapper;
        this.catalogDao = catalogDao;
        this.orderDetailMapper = orderDetailMapper;
        this.deliveryDao = deliveryDao;
        this.businessOrderMapper = businessOrderMapper;
    }

    public void recordArrival(String orderId, long now) {
        Map<String, Object> rule = new LinkedHashMap<>(operationsConfigMapper.findLatestBatchRule());
        rule.put("peakPeriods", catalogDao.listPeakPeriods(rule.get("id")));
        orderDetailMapper.recordArrival(orderId, now, secondDeparture(now, rule), rule.get("id"));
    }

    public static long secondDeparture(long arrival, Map<String, Object> rule) {
        LocalDate day = Instant.ofEpochMilli(arrival).atZone(CAMPUS_ZONE).toLocalDate();
        LocalTime serviceStart = LocalTime.parse(rule.get("service_start").toString());
        LocalTime serviceEnd = LocalTime.parse(rule.get("service_end").toString());
        List<?> periods = rule.get("peakPeriods") instanceof List<?> list ? list
                : List.of(Map.of("start", rule.get("peak_start"), "end", rule.get("peak_end")));
        int regular = ((Number) rule.get("regular_batch")).intValue();
        int peak = ((Number) rule.get("peak_batch")).intValue();
        if (regular < 1 || peak < 1) throw new IllegalStateException("配送批次间隔无效");
        List<Long> departures = new ArrayList<>();
        for (int offset = 0; offset < 3; offset++) {
            LocalDate date = day.plusDays(offset);
            LocalTime cursor = serviceStart;
            for (Object value : periods) {
                var period = (Map<?, ?>) value;
                LocalTime start = LocalTime.parse(period.get("start").toString());
                LocalTime end = LocalTime.parse(period.get("end").toString());
                addDepartures(departures, date, cursor, start, regular);
                addDepartures(departures, date, start, end, peak);
                cursor = end;
            }
            addDepartures(departures, date, cursor, serviceEnd, regular);
        }
        return departures.stream().filter(instant -> instant > arrival).skip(1).findFirst().orElseThrow();
    }

    private static void addDepartures(List<Long> departures, LocalDate date, LocalTime from, LocalTime to, int interval) {
        if (!from.isBefore(to)) return;
        var end = date.atTime(to);
        for (var next = date.atTime(from).plusMinutes(interval); next.isBefore(end); next = next.plusMinutes(interval)) {
            departures.add(next.atZone(CAMPUS_ZONE).toInstant().toEpochMilli());
        }
        // 运营时段切换时结束当前批次，下一时段从自己的起点计算。
        departures.add(end.atZone(CAMPUS_ZONE).toInstant().toEpochMilli());
    }

    @Scheduled(fixedDelayString = "${app.delivery-batch-scan-ms:30000}", initialDelay = 10000)
    public void flagOverdue() {
        long now = System.currentTimeMillis();
        var orderIds = deliveryDao.findOverdueAwaitingRiderOrderIds(now, WAITING);
        for (String orderId : orderIds) {
            businessOrderMapper.flagPickupOverdue(orderId, WAITING, Intervention.PICKUP_OVERDUE.name());
        }
    }
}
