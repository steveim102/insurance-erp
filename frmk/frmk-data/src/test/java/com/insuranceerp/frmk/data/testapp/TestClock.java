package com.insuranceerp.frmk.data.testapp;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** 테스트에서 시각을 정해 두는 시계 */
public class TestClock extends Clock {

    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    private Instant instant = Instant.now();

    public void set(LocalDateTime dateTime) {
        instant = dateTime.atZone(ZONE).toInstant();
    }

    @Override
    public ZoneId getZone() {
        return ZONE;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(instant, zone);
    }

    @Override
    public Instant instant() {
        return instant;
    }
}
