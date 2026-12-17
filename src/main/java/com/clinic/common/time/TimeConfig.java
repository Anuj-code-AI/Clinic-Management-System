package com.clinic.common.time;

import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.TimeZone;

/**
 * Central time configuration.
 * <p>
 * Keeps the JVM default timezone in UTC so JDBC/Hibernate {@code TIME} and
 * {@code TIMESTAMPTZ} bindings never inherit the host OS timezone, while
 * exposing a clinic-zoned {@link Clock} for all business-time calculations.
 */
@Configuration
public class TimeConfig {

    @PostConstruct
    void enforceUtcJvmDefaultTimeZone() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    @Bean
    public Clock clinicClock(ClinicTimeProperties properties) {
        return Clock.system(properties.zoneId());
    }
}
