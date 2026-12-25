package com.clinic.service;

import com.clinic.audit.service.AuditLogService;
import com.clinic.dto.request.WalkInRequest;
import com.clinic.dto.response.WalkInResponse;
import com.clinic.exception.exceptions.ResourceNotFoundException;
import com.clinic.model.entity.Patient;
import com.clinic.model.entity.QueueEntry;
import com.clinic.repository.PatientRepository;
import com.clinic.repository.QueueEntryRepository;
import com.clinic.security.CustomUserDetails;
import com.clinic.util.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.clinic.common.time.TimeProvider;
import com.clinic.notification.sse.SseAfterCommitPublisher;
import com.clinic.notification.sse.SseEventType;
import com.clinic.model.enums.Role;
import java.util.Set;

import java.time.LocalDate;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WalkInServiceImpl implements WalkInService {

    private final TimeProvider timeProvider;
    private final PatientRepository patientRepository;
    private final QueueEntryRepository queueEntryRepository;
    private final DailyQueueCounterService dailyQueueCounterService;
    private final AuditLogService auditLogService;
    private final ClientIpResolver clientIpResolver;
    private final SseAfterCommitPublisher ssePublisher;


    @Override
    @Transactional
    public WalkInResponse registerWalkIn(
            WalkInRequest request,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {

        Objects.requireNonNull(request, "Walk-in request is required");
        Objects.requireNonNull(principal, "Authenticated user is required");

        // 1. Find existing patient or create a new patient.
        Patient patient = resolvePatient(request);

        // 2. Get clinic's current date.
        LocalDate queueDate = timeProvider.today();

        // 3. Allocate next queue number.
        Integer queueNumber = dailyQueueCounterService.allocateNextNumber(
                queueDate,
                principal,
                httpRequest
        );

        // 4. Create walk-in queue entry.
        QueueEntry queueEntry = QueueEntry.createWalkIn(
                patient,
                queueDate,
                queueNumber
        );

        QueueEntry savedEntry = queueEntryRepository.save(queueEntry);

        // 5. Record walk-in registration.
        auditLogService.recordBusinessEvent(
                principal.getId(),
                principal.getUsername(),
                "WALK_IN_REGISTERED",
                "QUEUE_ENTRY",
                savedEntry.getId().toString(),
                getClientIp(httpRequest),
                "Walk-in registered for patient "
                        + patient.getId()
                        + " with queue number "
                        + queueNumber
        );

        ssePublisher.publish(SseEventType.WALK_IN_REGISTERED, savedEntry.getId(), Set.of(Role.DOCTOR, Role.STAFF));

        return new WalkInResponse(
                savedEntry.getId(),
                patient.getId(),
                patient.getFullName(),
                savedEntry.getQueueDate(),
                savedEntry.getQueueNumber(),
                savedEntry.getSource(),
                savedEntry.getStatus(),
                savedEntry.getCreatedAt()
        );
    }

    private Patient resolvePatient(WalkInRequest request) {

        // Existing patient selected by staff.
        if (request.patientId() != null) {
            return patientRepository
                    .findByIdAndActiveTrue(request.patientId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Active patient not found"
                            )
                    );
        }

        // New patient registration.
        if (request.fullName() == null
                || request.fullName().isBlank()) {
            throw new IllegalArgumentException(
                    "Patient name is required"
            );
        }

        if (request.phone() == null
                || request.phone().isBlank()) {
            throw new IllegalArgumentException(
                    "Patient phone number is required"
            );
        }

        Patient patient = Patient.create(
                request.fullName().trim(),
                request.phone().trim(),
                request.email(),
                request.dateOfBirth(),
                request.gender(),
                request.address()
        );

        return patientRepository.save(patient);
    }

    private String getClientIp(HttpServletRequest request) {
        return clientIpResolver.resolveClientIp(request);
    }
}
