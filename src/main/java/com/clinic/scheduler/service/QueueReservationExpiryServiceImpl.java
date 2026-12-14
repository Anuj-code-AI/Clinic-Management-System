package com.clinic.scheduler.service;

import com.clinic.appointment.model.entity.Appointment;
import com.clinic.booking.config.BookingProperties;
import com.clinic.model.entity.QueueEntry;
import com.clinic.model.enums.QueueStatus;
import com.clinic.repository.QueueEntryRepository;
import com.clinic.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class QueueReservationExpiryServiceImpl
        implements QueueReservationExpiryService {

    private final QueueEntryRepository queueEntryRepository;
    private final AuditLogService auditLogService;
    private final BookingProperties bookingProperties;

    @Value("${app.booking.reservation-grace-period-minutes:10}")
    private int gracePeriodMinutes;

    @Value("${app.booking.reservation-expiry.batch-size:100}")
    private int batchSize;

    @Override
    @Transactional
    public int expireMissedReservations() {

        if (gracePeriodMinutes < 0) {
            throw new IllegalStateException(
                    "Reservation grace period cannot be negative"
            );
        }

        if (batchSize < 1) {
            throw new IllegalStateException(
                    "Reservation expiry batch size must be positive"
            );
        }

        ZoneId clinicZone = bookingProperties.zoneId();
        OffsetDateTime now = OffsetDateTime.now(clinicZone);

        List<QueueEntry> expiredEntries =
                queueEntryRepository.findExpiredReservationsForUpdate(
                        now,
                        clinicZone.getId(),
                        gracePeriodMinutes,
                        batchSize
                );

        int processed = 0;

        for (QueueEntry queueEntry : expiredEntries) {

            if (queueEntry.getStatus() != QueueStatus.RESERVED) {
                continue;
            }

            Appointment appointment = queueEntry.getAppointment();

            if (appointment == null) {
                continue;
            }

            queueEntry.expire();
            appointment.markNoShow();

            auditLogService.recordBusinessEvent(
                    null,
                    "SYSTEM_QUEUE_EXPIRY",
                    "QUEUE_RESERVATION_EXPIRED",
                    "QUEUE_ENTRY",
                    queueEntry.getId().toString(),
                    null,
                    "Online appointment reservation expired after grace period."
            );

            processed++;
        }

        return processed;
    }
}
