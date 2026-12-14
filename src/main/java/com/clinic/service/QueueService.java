package com.clinic.service;

import com.clinic.dto.response.QueueEntryResponse;
import com.clinic.model.enums.QueueSource;
import com.clinic.model.enums.QueueStatus;
import com.clinic.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.UUID;

public interface QueueService {

    Page<QueueEntryResponse> getQueue(
            LocalDate date,
            QueueStatus status,
            QueueSource source,
            String search,
            Pageable pageable
    );

    QueueEntryResponse startConsultation(
            UUID queueEntryId,
            CustomUserDetails principal,
            HttpServletRequest request
    );

    QueueEntryResponse completeConsultation(
            UUID queueEntryId,
            CustomUserDetails principal,
            HttpServletRequest request
    );

    QueueEntryResponse skipPatient(
            UUID queueEntryId,
            CustomUserDetails principal,
            HttpServletRequest request
    );

    QueueEntryResponse cancelQueueEntry(
            UUID queueEntryId,
            String reason,
            CustomUserDetails principal,
            HttpServletRequest request
    );

    QueueEntryResponse checkIn(
            UUID queueEntryId,
            CustomUserDetails principal,
            HttpServletRequest request
    );
}
