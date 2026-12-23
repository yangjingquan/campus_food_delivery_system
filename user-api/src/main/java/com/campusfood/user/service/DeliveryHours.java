package com.campusfood.user.service;

import com.campusfood.user.mapper.OperationsConfigMapper;
import java.time.Clock;
import java.time.LocalTime;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** 外卖接单使用校园当地时间，包含开始时间，不含结束时间。 */
@Component
public class DeliveryHours {
    private final OperationsConfigMapper configs;
    private final Clock clock;

    @Autowired
    public DeliveryHours(OperationsConfigMapper configs) {
        this(configs, Clock.systemUTC());
    }

    DeliveryHours(OperationsConfigMapper configs, Clock clock) {
        this.configs = configs;
        this.clock = clock.withZone(ZoneId.of("Asia/Shanghai"));
    }

    public boolean isOpen() {
        var config = configs.findLatest();
        if (config == null) return false;
        var now = LocalTime.now(clock);
        return !now.isBefore(LocalTime.parse(config.getServiceStart()))
                && now.isBefore(LocalTime.parse(config.getServiceEnd()));
    }
}
