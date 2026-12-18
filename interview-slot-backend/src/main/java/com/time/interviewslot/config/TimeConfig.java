package com.time.interviewslot.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Slot dates/times are wall-clock values in this zone (default Asia/Kolkata). */
@Configuration
public class TimeConfig {

    @Bean
    public Clock appClock(@Value("${app.timezone}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }
}
