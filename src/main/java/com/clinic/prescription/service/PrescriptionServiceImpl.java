package com.clinic.prescription.service;

import com.clinic.exception.exceptions.ResourceConflictException;
import com.clinic.exception.exceptions.ResourceNotFoundException;
import com.clinic.model.entity.QueueEntry;
import com.clinic.model.entity.User;
import com.clinic.outbox.repository.PrescriptionDeliveryOutboxRepository;
import com.clinic.outbox.service.PrescriptionDeliveryOutboxService;
import com.clinic.prescription.dto.request.AddPrescriptionItemRequest;
import com.clinic.prescription.dto.request.CreatePrescriptionRequest;
import com.clinic.prescription.dto.request.UpdatePrescriptionDraftRequest;
import com.clinic.prescription.dto.response.PrescriptionResponse;
import com.clinic.prescription.entity.Prescription;
import com.clinic.prescription.entity.PrescriptionItem;
import com.clinic.prescription.repository.PrescriptionRepository;
import com.clinic.repository.PatientConsentRepository;
import com.clinic.repository.PatientRepository;
import com.clinic.repository.QueueEntryRepository;
import com.clinic.repository.UserRepository;
import com.clinic.security.CustomUserDetails;
import com.clinic.audit.service.AuditLogService;
import com.clinic.util.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.clinic.model.enums.ConsentType;
import com.clinic.outbox.model.enums.DeliveryStatus;
import com.clinic.util.WhatsAppPhoneNumber;
import com.clinic.notification.sse.SseAfterCommitPublisher;
import com.clinic.notification.sse.SseEventType;
import com.clinic.model.enums.Role;
import com.clinic.stock.entity.StockItem;
import com.clinic.stock.repository.StockItemRepository;
import java.util.Set;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PrescriptionServiceImpl implements PrescriptionService {

    private final PrescriptionDeliveryOutboxService deliveryOutboxService;
    private final PatientConsentRepository patientConsentRepository;
    private final PatientRepository patientRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final QueueEntryRepository queueEntryRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final PrescriptionDeliveryOutboxRepository prescriptionDeliveryOutboxRepository;
    private final ClientIpResolver clientIpResolver;
    private final SseAfterCommitPublisher ssePublisher;
    private final StockItemRepository stockItemRepository;

    @Override
    @Transactional
    public PrescriptionResponse create(
            CreatePrescriptionRequest request,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        QueueEntry queueEntry = queueEntryRepository
                .findByIdForUpdate(request.queueEntryId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Queue entry not found"));

        if (prescriptionRepository.existsByQueueEntry_Id(queueEntry.getId())) {
            throw new ResourceConflictException(
                    "A prescription already exists for this visit"
            );
        }

        User doctor = userRepository.findById(principal.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Doctor account not found"));

        Prescription prescription = Prescription.create(
                queueEntry,
                queueEntry.getPatient(),
                doctor,
                request.diagnosis(),
                request.notes(),
                request.followUpDate()
        );

        Prescription saved = prescriptionRepository.save(prescription);

        audit(
                principal,
                httpRequest,
                "PRESCRIPTION_CREATED",
                saved,
                "Draft prescription created"
        );

        return PrescriptionResponse.from(saved);
    }

    @Override
    @Transactional
    public PrescriptionResponse updateDraftMetadata(UUID prescriptionId, UpdatePrescriptionDraftRequest request,
            CustomUserDetails principal, HttpServletRequest httpRequest) {
        Prescription prescription = getPrescriptionForUpdate(prescriptionId);
        prescription.updateDraftMetadata(request.diagnosis(), request.notes(), request.followUpDate());
        audit(principal, httpRequest, "PRESCRIPTION_DRAFT_UPDATED", prescription,
                "Draft metadata updated");
        return PrescriptionResponse.from(prescription);
    }

    @Override
    public PrescriptionResponse getById(UUID id) {
        Prescription prescription = prescriptionRepository
                .findDetailedById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Prescription not found"));

        return PrescriptionResponse.from(prescription);
    }

    @Override
    public PrescriptionResponse getByQueueEntryId(UUID queueEntryId) {
        Prescription prescription = prescriptionRepository
                .findByQueueEntry_Id(queueEntryId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Prescription not found for this visit"
                        ));

        return PrescriptionResponse.from(prescription);
    }

    @Override
    public Page<PrescriptionResponse> getByPatientId(UUID patientId, Pageable pageable) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found");
        }

        return prescriptionRepository.findByPatient_Id(patientId, pageable)
                .map(PrescriptionResponse::from);
    }

    @Override
    @Transactional
    public PrescriptionResponse addItem(
            UUID prescriptionId,
            AddPrescriptionItemRequest request,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        Prescription prescription = getPrescriptionForUpdate(prescriptionId);

        // Inventory is optional metadata for later dispensing. A missing, inactive, or
        // zero-quantity catalogue item must never prevent the doctor from prescribing.
        StockItem stockItem = request.stockItemId() == null
                ? null
                : stockItemRepository.findByIdAndActiveTrue(request.stockItemId()).orElse(null);

        PrescriptionItem item = PrescriptionItem.create(
                request.medicineName().trim(),
                request.dosage().trim(),
                request.frequency().trim(),
                request.durationDays(),
                request.quantity(),
                request.instructions(),
                request.sortOrder(),
                stockItem
        );

        prescription.addItem(item);

        audit(
                principal,
                httpRequest,
                "PRESCRIPTION_ITEM_ADDED",
                prescription,
                "Medicine item added: " + request.medicineName()
        );

        return PrescriptionResponse.from(prescription);
    }

    @Override
    @Transactional
    public PrescriptionResponse removeItem(
            UUID prescriptionId,
            UUID itemId,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        Prescription prescription = getPrescriptionForUpdate(prescriptionId);

        PrescriptionItem item = prescription.getItems().stream()
                .filter(existing -> existing.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Prescription item not found"
                        ));

        prescription.removeItem(item);

        audit(
                principal,
                httpRequest,
                "PRESCRIPTION_ITEM_REMOVED",
                prescription,
                "Prescription item removed: " + itemId
        );

        return PrescriptionResponse.from(prescription);
    }

    @Override
    @Transactional
    public PrescriptionResponse finalizePrescription(
            UUID prescriptionId,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        Prescription prescription = getPrescriptionForUpdate(prescriptionId);

        prescription.finalizePrescription();

        audit(
                principal,
                httpRequest,
                "PRESCRIPTION_FINALIZED",
                prescription,
                "Prescription finalized"
        );

        ssePublisher.publish(SseEventType.PRESCRIPTION_FINALIZED, prescription.getId(), Set.of(Role.DOCTOR, Role.STAFF));
        return PrescriptionResponse.from(prescription);
    }

    @Override
    @Transactional
    public PrescriptionResponse voidPrescription(
            UUID prescriptionId,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        Prescription prescription = getPrescriptionForUpdate(prescriptionId);

        prescription.voidPrescription();

        audit(
                principal,
                httpRequest,
                "PRESCRIPTION_VOIDED",
                prescription,
                "Prescription voided"
        );

        ssePublisher.publish(SseEventType.PRESCRIPTION_VOIDED, prescription.getId(), Set.of(Role.DOCTOR, Role.STAFF));
        return PrescriptionResponse.from(prescription);
    }

    @Override
    @Transactional
    public void requestWhatsAppDelivery(
            UUID prescriptionId,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        Prescription prescription = getPrescriptionForUpdate(prescriptionId);

        if (prescription.getStatus()
                != com.clinic.prescription.enums.PrescriptionStatus.FINALIZED) {
            throw new ResourceConflictException(
                    "Only finalized prescriptions can be sent"
            );
        }

        boolean consentGranted = patientConsentRepository
                .findFirstByPatient_IdAndConsentTypeOrderByRecordedAtDesc(
                        prescription.getPatient().getId(),
                        ConsentType.WHATSAPP_PRESCRIPTION_DELIVERY
                )
                .map(consent -> consent.isGranted())
                .orElse(false);

        if (!consentGranted) {
            throw new ResourceConflictException(
                    "Patient has not granted WhatsApp prescription delivery consent"
            );
        }

        boolean activeDeliveryExists =
                prescriptionDeliveryOutboxRepository
                        .existsByPrescriptionIdAndStatusIn(
                                prescriptionId,
                                java.util.List.of(
                                        DeliveryStatus.PENDING,
                                        DeliveryStatus.PROCESSING,
                                        DeliveryStatus.SUBMITTED,
                                        DeliveryStatus.DELIVERED
                                )
                        );

        if (activeDeliveryExists) {
            throw new ResourceConflictException(
                    "A prescription delivery has already been submitted"
            );
        }

        String phone = WhatsAppPhoneNumber.normalize(
                prescription.getPatientPhoneSnapshot()
        );

        deliveryOutboxService.enqueue(
                prescription.getId(),
                prescription.getPatient().getId(),
                phone
        );

        audit(
                principal,
                httpRequest,
                "PRESCRIPTION_WHATSAPP_QUEUED",
                prescription,
                "Prescription delivery queued"
        );
    }

    private Prescription getPrescriptionForUpdate(UUID id) {
        return prescriptionRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Prescription not found"));
    }

    private void audit(
            CustomUserDetails principal,
            HttpServletRequest request,
            String action,
            Prescription prescription,
            String details
    ) {
        auditLogService.recordBusinessEvent(
                principal.getId(),
                principal.getUsername(),
                action,
                "PRESCRIPTION",
                prescription.getId().toString(),
                clientIpResolver.resolveClientIp(request),
                details
        );
    }
}