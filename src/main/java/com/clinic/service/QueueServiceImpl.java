package com.clinic.service;

import com.clinic.appointment.model.entity.Appointment;
import com.clinic.audit.service.AuditLogService;
import com.clinic.dto.response.QueueEntryResponse;
import com.clinic.exception.exceptions.ResourceNotFoundException;
import com.clinic.model.entity.QueueEntry;
import com.clinic.model.enums.QueueSource;
import com.clinic.model.enums.QueueStatus;
import com.clinic.repository.QueueEntryRepository;
import com.clinic.security.CustomUserDetails;
import com.clinic.util.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.clinic.common.time.TimeProvider;
import com.clinic.appointment.model.enums.AppointmentStatus;
import com.clinic.exception.exceptions.ResourceConflictException;
import com.clinic.notification.sse.SseAfterCommitPublisher;
import com.clinic.notification.sse.SseEventType;
import com.clinic.model.enums.Role;
import java.util.Set;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QueueServiceImpl implements QueueService {

    @Value("${app.booking.reservation-grace-period-minutes:10}")
    private int reservationGracePeriodMinutes;

    private final TimeProvider timeProvider;
    private final QueueEntryRepository queueEntryRepository;
    private final AuditLogService auditLogService;
    private final ClientIpResolver clientIpResolver;
    private final SseAfterCommitPublisher ssePublisher;

    @Override
    public Page<QueueEntryResponse> getQueue(
            LocalDate date,
            QueueStatus status,
            QueueSource source,
            String search,
            Pageable pageable
    ) {
        LocalDate queueDate = date != null
                ? date
                : timeProvider.today();

        String searchPattern = (search == null || search.isBlank())
                ? null
                : "%" + search.trim().toLowerCase(Locale.ROOT) + "%";

        return queueEntryRepository.searchQueue(
                queueDate,
                status,
                source,
                searchPattern,
                pageable
        ).map(QueueEntryResponse::from);
    }

    @Override
    @Transactional
    public QueueEntryResponse startConsultation(
            UUID queueEntryId,
            CustomUserDetails principal,
            HttpServletRequest request
    ) {
        QueueEntry entry = getEntryForUpdate(queueEntryId);

        entry.startConsultation();

        audit(
                principal,
                request,
                "CONSULTATION_STARTED",
                entry,
                "Consultation started"
        );

        ssePublisher.publish(SseEventType.CONSULTATION_STARTED, entry.getId(), Set.of(Role.DOCTOR, Role.STAFF));

        return QueueEntryResponse.from(entry);
    }

    @Override
    @Transactional
    public QueueEntryResponse completeConsultation(
            UUID queueEntryId,
            CustomUserDetails principal,
            HttpServletRequest request
    ) {
        QueueEntry entry = getEntryForUpdate(queueEntryId);

        entry.completeConsultation();

        Appointment appointment = entry.getAppointment();

        if (appointment != null) {
            appointment.complete();
        }

        audit(
                principal,
                request,
                "CONSULTATION_COMPLETED",
                entry,
                "Consultation completed"
        );

        ssePublisher.publish(SseEventType.CONSULTATION_COMPLETED, entry.getId(), Set.of(Role.DOCTOR, Role.STAFF));

        return QueueEntryResponse.from(entry);
    }

    @Override
    @Transactional
    public QueueEntryResponse skipPatient(
            UUID queueEntryId,
            CustomUserDetails principal,
            HttpServletRequest request
    ) {
        QueueEntry entry = getEntryForUpdate(queueEntryId);

        entry.skip();

        // Do not automatically mark the appointment NO_SHOW.
        // The clinic may decide whether the patient actually missed it.

        audit(
                principal,
                request,
                "QUEUE_ENTRY_SKIPPED",
                entry,
                "Patient skipped from queue"
        );

        ssePublisher.publish(SseEventType.QUEUE_ENTRY_SKIPPED, entry.getId(), Set.of(Role.DOCTOR, Role.STAFF));

        return QueueEntryResponse.from(entry);
    }

    @Override
    @Transactional
    public QueueEntryResponse cancelQueueEntry(
            UUID queueEntryId,
            String reason,
            CustomUserDetails principal,
            HttpServletRequest request
    ) {
        QueueEntry entry = getEntryForUpdate(queueEntryId);

        entry.cancel();

        Appointment appointment = entry.getAppointment();

        if (appointment != null) {
            appointment.cancel();
        }

        audit(
                principal,
                request,
                "QUEUE_ENTRY_CANCELLED",
                entry,
                "Cancellation reason: " + reason.trim()
        );

        ssePublisher.publish(SseEventType.QUEUE_ENTRY_CANCELLED, entry.getId(), Set.of(Role.DOCTOR, Role.STAFF));

        return QueueEntryResponse.from(entry);
    }

    @Override
    @Transactional
    public QueueEntryResponse checkIn(
            UUID queueEntryId,
            CustomUserDetails principal,
            HttpServletRequest request
    ) {
        QueueEntry entry = getEntryForUpdate(queueEntryId);

        if (entry.getStatus() != QueueStatus.RESERVED) {
            throw new ResourceConflictException(
                    "Only reserved online appointments can be checked in"
            );
        }

        Appointment appointment = entry.getAppointment();

        if (appointment == null) {
            throw new ResourceConflictException(
                    "Appointment not found for this reservation"
            );
        }

        if (appointment.getStatus() != AppointmentStatus.BOOKED
                && appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new ResourceConflictException(
                    "Appointment cannot be checked in"
            );
        }

        Instant now = timeProvider.now();

        LocalDate clinicDate = timeProvider.today();

        if (!appointment.getAppointmentDate().equals(clinicDate)) {
            throw new ResourceConflictException(
                    "Check-in is only available on the appointment date"
            );
        }

        Instant graceCutoff = timeProvider.toClinicInstant(
                        appointment.getAppointmentDate(),
                        appointment.getStartTime()
                )
                .plusSeconds(gracePeriodMinutes() * 60L);

        if (!now.isBefore(graceCutoff)) {
            throw new ResourceConflictException(
                    "The appointment check-in grace period has expired"
            );
        }

        // Update appointment and queue entry in the same transaction.
        appointment.markCheckedIn();
        entry.checkIn();

        audit(
                principal,
                request,
                "QUEUE_ENTRY_CHECKED_IN",
                entry,
                "Online appointment reservation checked in"
        );

        ssePublisher.publish(SseEventType.QUEUE_ENTRY_CHECKED_IN, entry.getId(), Set.of(Role.DOCTOR, Role.STAFF));

        return QueueEntryResponse.from(entry);
    }

    private QueueEntry getEntryForUpdate(UUID id) {
        return queueEntryRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Queue entry not found"
                        )
                );
    }

    private void audit(
            CustomUserDetails principal,
            HttpServletRequest request,
            String action,
            QueueEntry entry,
            String details
    ) {
        auditLogService.recordBusinessEvent(
                principal.getId(),
                principal.getUsername(),
                action,
                "QUEUE_ENTRY",
                entry.getId().toString(),
                clientIpResolver.resolveClientIp(request),
                details
        );
    }

    private int gracePeriodMinutes() {
        if (reservationGracePeriodMinutes < 0) {
            throw new IllegalStateException(
                    "Reservation grace period cannot be negative"
            );
        }

        return reservationGracePeriodMinutes;
    }
}
