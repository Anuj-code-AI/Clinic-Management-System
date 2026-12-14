package com.clinic.scheduler;

import com.clinic.scheduler.service.QueueReservationExpiryService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QueueReservationExpiryScheduler {

    private final QueueReservationExpiryService expiryService;

    @Scheduled(
            fixedDelayString =
                    "${app.booking.reservation-expiry.fixed-delay-ms:30000}"
    )
    public void expireMissedReservations() {
        expiryService.expireMissedReservations();
    }
}
