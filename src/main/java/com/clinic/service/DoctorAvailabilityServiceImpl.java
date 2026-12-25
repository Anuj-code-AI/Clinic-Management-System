package com.clinic.service;

import com.clinic.audit.service.AuditLogService;
import com.clinic.dto.request.DoctorAvailabilityRequest;
import com.clinic.dto.response.DoctorAvailabilityResponse;
import com.clinic.exception.exceptions.ResourceConflictException;
import com.clinic.exception.exceptions.ResourceNotFoundException;
import com.clinic.model.entity.DoctorAvailability;
import com.clinic.repository.DoctorAvailabilityRepository;
import com.clinic.security.CustomUserDetails;
import com.clinic.util.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DoctorAvailabilityServiceImpl implements DoctorAvailabilityService {

    private final DoctorAvailabilityRepository availabilityRepository;
    private final AuditLogService auditLogService;
    private final ClientIpResolver clientIpResolver;

    @Override
    @Transactional
    public DoctorAvailabilityResponse createAvailability(
            DoctorAvailabilityRequest request,
            CustomUserDetails principal,
            HttpServletRequest httpRequest) {

        validateTimeRange(request);

        validateNoOverlap(
                request.dayOfWeek(),
                request.startTime(),
                request.endTime(),
                null
        );

        DoctorAvailability availability = DoctorAvailability.create(
                request.dayOfWeek(),
                request.startTime(),
                request.endTime()
        );

        DoctorAvailability saved = availabilityRepository.save(availability);
        DoctorAvailabilityResponse response = toResponse(saved);

        auditLogService.recordBusinessEvent(
                principal.getId(),
                principal.getUsername(),
                "DOCTOR_AVAILABILITY_CREATED",
                "DOCTOR_AVAILABILITY",
                response.id().toString(),
                getClientIp(httpRequest),
                "Created working period: day=" + response.dayOfWeek()
                        + ", start=" + response.startTime()
                        + ", end=" + response.endTime()
        );

        return response;
    }

    @Override
    public List<DoctorAvailabilityResponse> getAllAvailability() {
        return availabilityRepository.findAllByOrderByDayOfWeekAscStartTimeAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public DoctorAvailabilityResponse getAvailabilityById(UUID id) {
        DoctorAvailability availability = findAvailability(id);
        return toResponse(availability);
    }

    @Override
    @Transactional
    public DoctorAvailabilityResponse updateAvailability(
            UUID id,
            DoctorAvailabilityRequest request,
            CustomUserDetails principal,
            HttpServletRequest httpRequest) {

        validateTimeRange(request);

        DoctorAvailability availability = findAvailability(id);

        boolean scheduleChanged = request.dayOfWeek() != availability.getDayOfWeek()
                || !request.startTime().equals(availability.getStartTime())
                || !request.endTime().equals(availability.getEndTime());

        if (scheduleChanged && availability.isActive()) {
            validateNoOverlap(
                    request.dayOfWeek(),
                    request.startTime(),
                    request.endTime(),
                    id
            );
        }

        availability.updateSchedule(
                request.dayOfWeek(),
                request.startTime(),
                request.endTime()
        );

        DoctorAvailability updated = availabilityRepository.save(availability);
        DoctorAvailabilityResponse response = toResponse(updated);

        auditLogService.recordBusinessEvent(
                principal.getId(),
                principal.getUsername(),
                "DOCTOR_AVAILABILITY_UPDATED",
                "DOCTOR_AVAILABILITY",
                id.toString(),
                getClientIp(httpRequest),
                "Updated working period: day=" + response.dayOfWeek()
                        + ", start=" + response.startTime()
                        + ", end=" + response.endTime()
        );

        return response;
    }

    @Override
    @Transactional
    public DoctorAvailabilityResponse updateAvailabilityStatus(
            UUID id,
            Boolean active,
            CustomUserDetails principal,
            HttpServletRequest httpRequest) {

        if (active == null) {
            throw new IllegalArgumentException("Active status is required");
        }

        DoctorAvailability availability = findAvailability(id);

        if (availability.isActive() == active) {
            return toResponse(availability);
        }

        if (active) {
            validateNoOverlap(
                    availability.getDayOfWeek(),
                    availability.getStartTime(),
                    availability.getEndTime(),
                    id
            );
        }

        availability.setActive(active);

        DoctorAvailability updated = availabilityRepository.save(availability);
        DoctorAvailabilityResponse response = toResponse(updated);

        String action = Boolean.TRUE.equals(response.active())
                ? "DOCTOR_AVAILABILITY_ACTIVATED"
                : "DOCTOR_AVAILABILITY_DEACTIVATED";

        auditLogService.recordBusinessEvent(
                principal.getId(),
                principal.getUsername(),
                action,
                "DOCTOR_AVAILABILITY",
                id.toString(),
                getClientIp(httpRequest),
                "Working period active status changed to: " + response.active()
        );

        return response;
    }

    @Override
    @Transactional
    public void deleteAvailability(
            UUID id,
            CustomUserDetails principal,
            HttpServletRequest httpRequest) {

        DoctorAvailability availability = findAvailability(id);

        availabilityRepository.delete(availability);

        auditLogService.recordBusinessEvent(
                principal.getId(),
                principal.getUsername(),
                "DOCTOR_AVAILABILITY_DELETED",
                "DOCTOR_AVAILABILITY",
                id.toString(),
                getClientIp(httpRequest),
                "Deleted working period"
        );
    }

    private DoctorAvailability findAvailability(UUID id) {
        return availabilityRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Doctor availability not found: " + id
                        )
                );
    }

    private void validateTimeRange(DoctorAvailabilityRequest request) {
        Objects.requireNonNull(request, "Availability request is required");
        Objects.requireNonNull(request.dayOfWeek(), "Day of week is required");
        Objects.requireNonNull(request.startTime(), "Start time is required");
        Objects.requireNonNull(request.endTime(), "End time is required");

        if (!request.startTime().isBefore(request.endTime())) {
            throw new IllegalArgumentException(
                    "Start time must be earlier than end time"
            );
        }
    }

    private void validateNoOverlap(
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime,
            UUID excludeId) {

        boolean overlapping = availabilityRepository.existsOverlappingAvailability(
                dayOfWeek,
                startTime,
                endTime,
                excludeId
        );

        if (overlapping) {
            throw new ResourceConflictException(
                    "Working hours overlap with an existing active period"
            );
        }
    }

    private String getClientIp(HttpServletRequest request) {
        return clientIpResolver.resolveClientIp(request);
    }

    private DoctorAvailabilityResponse toResponse(DoctorAvailability availability) {
        return new DoctorAvailabilityResponse(
                availability.getId(),
                availability.getDayOfWeek(),
                availability.getStartTime(),
                availability.getEndTime(),
                availability.isActive(),
                availability.getCreatedAt(),
                availability.getUpdatedAt()
        );
    }
}