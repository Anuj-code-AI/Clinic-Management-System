package com.clinic.service;

import com.clinic.dto.response.QueueEntryResponse;
import com.clinic.exception.exceptions.ResourceNotFoundException;
import com.clinic.model.entity.Appointment;
import com.clinic.model.entity.QueueEntry;
import com.clinic.model.enums.QueueSource;
import com.clinic.model.enums.QueueStatus;
import com.clinic.repository.QueueEntryRepository;
import com.clinic.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QueueServiceImpl implements QueueService {

    private static final ZoneId CLINIC_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final QueueEntryRepository queueEntryRepository;
    private final AuditLogService auditLogService;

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
                : LocalDate.now(CLINIC_ZONE);

        String normalizedSearch = search == null || search.isBlank()
                ? null
                : search.trim();

        return queueEntryRepository.searchQueue(
                queueDate,
                status,
                source,
                normalizedSearch,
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
                request != null ? request.getRemoteAddr() : null,
                details
        );
    }
}
