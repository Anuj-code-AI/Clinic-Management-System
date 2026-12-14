package com.clinic.booking.dto.response;

import java.time.LocalDate;
import java.util.List;

public record AvailableSlotsResponse(
        LocalDate date,
        String timezone,
        int slotDurationMinutes,
        List<AvailableSlotResponse> slots
) {
}