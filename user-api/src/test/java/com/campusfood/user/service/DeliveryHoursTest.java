package com.campusfood.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.campusfood.user.domain.OperationsConfig;
import com.campusfood.user.mapper.OperationsConfigMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DeliveryHoursTest {
    @ParameterizedTest
    @CsvSource({"02:29:59,false", "02:30:00,true", "12:29:59,true", "12:30:00,false", "13:46:00,false"})
    void usesShanghaiTimeAndLatestSchedule(String utcTime, boolean open) {
        var configs = mock(OperationsConfigMapper.class);
        var config = new OperationsConfig();
        config.setServiceStart("10:30");
        config.setServiceEnd("20:30");
        when(configs.findLatest()).thenReturn(config);
        var clock = Clock.fixed(Instant.parse("2026-12-23T" + utcTime + "Z"), ZoneOffset.UTC);
        assertEquals(open, new DeliveryHours(configs, clock).isOpen());
    }
}
