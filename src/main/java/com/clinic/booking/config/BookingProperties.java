package com.clinic.booking.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.ZoneId;

@ConfigurationProperties(prefix = "app.booking")
@Validated
public record BookingProperties(

        @NotBlank
        String timezone,

        @Min(1)
        @Max(365)
        int advanceBookingDays,

        @Min(5)
        @Max(120)
        int slotDurationMinutes

) {
    public ZoneId zoneId() {
        return ZoneId.of(timezone);
    }
}
