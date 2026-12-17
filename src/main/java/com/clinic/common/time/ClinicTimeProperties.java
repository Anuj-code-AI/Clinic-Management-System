package com.clinic.common.time;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.ZoneId;

/**
 * Centralized clinic timezone configuration bound from {@code app.booking.timezone}.
 */
@ConfigurationProperties(prefix = "app.booking")
@Validated
public record ClinicTimeProperties(

        @NotBlank
        String timezone

) {
    public ZoneId zoneId() {
        return ZoneId.of(timezone);
    }
}
