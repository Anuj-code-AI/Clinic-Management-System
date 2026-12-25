package com.clinic.prescription.service;

import com.clinic.exception.exceptions.ResourceNotFoundException;
import com.clinic.model.entity.Patient;
import com.clinic.model.entity.QueueEntry;
import com.clinic.model.entity.User;
import com.clinic.model.enums.QueueStatus;
import com.clinic.notification.sse.SseAfterCommitPublisher;
import com.clinic.outbox.repository.PrescriptionDeliveryOutboxRepository;
import com.clinic.outbox.service.PrescriptionDeliveryOutboxService;
import com.clinic.prescription.controller.PatientPrescriptionController;
import com.clinic.prescription.dto.response.PrescriptionResponse;
import com.clinic.prescription.entity.Prescription;
import com.clinic.prescription.enums.PrescriptionStatus;
import com.clinic.prescription.repository.PrescriptionRepository;
import com.clinic.repository.PatientConsentRepository;
import com.clinic.repository.PatientRepository;
import com.clinic.repository.QueueEntryRepository;
import com.clinic.repository.UserRepository;
import com.clinic.audit.service.AuditLogService;
import com.clinic.stock.repository.StockItemRepository;
import com.clinic.util.ClientIpResolver;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PatientPrescriptionHistoryServiceTest {

    private PrescriptionServiceImpl createService(
            PatientRepository patientRepository,
            PrescriptionRepository prescriptionRepository
    ) {
        return new PrescriptionServiceImpl(
                mock(PrescriptionDeliveryOutboxService.class),
                mock(PatientConsentRepository.class),
                patientRepository,
                prescriptionRepository,
                mock(QueueEntryRepository.class),
                mock(UserRepository.class),
                mock(AuditLogService.class),
                mock(PrescriptionDeliveryOutboxRepository.class),
                mock(ClientIpResolver.class),
                mock(SseAfterCommitPublisher.class),
                mock(StockItemRepository.class)
        );
    }

    @Test
    void getByPatientIdThrowsNotFoundWhenPatientDoesNotExist() {
        PatientRepository patientRepository = mock(PatientRepository.class);
        PrescriptionRepository prescriptionRepository = mock(PrescriptionRepository.class);
        PrescriptionServiceImpl service = createService(patientRepository, prescriptionRepository);

        UUID patientId = UUID.randomUUID();
        when(patientRepository.existsById(patientId)).thenReturn(false);

        Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "prescribedAt"));
        assertThrows(ResourceNotFoundException.class, () -> service.getByPatientId(patientId, pageable));
        verifyNoInteractions(prescriptionRepository);
    }

    @Test
    void getByPatientIdReturnsEmptyPageWhenPatientHasNoPrescriptions() {
        PatientRepository patientRepository = mock(PatientRepository.class);
        PrescriptionRepository prescriptionRepository = mock(PrescriptionRepository.class);
        PrescriptionServiceImpl service = createService(patientRepository, prescriptionRepository);

        UUID patientId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "prescribedAt"));

        when(patientRepository.existsById(patientId)).thenReturn(true);
        when(prescriptionRepository.findByPatient_Id(patientId, pageable)).thenReturn(Page.empty(pageable));

        Page<PrescriptionResponse> result = service.getByPatientId(patientId, pageable);

        assertTrue(result.isEmpty());
        assertEquals(0, result.getTotalElements());
        verify(prescriptionRepository).findByPatient_Id(patientId, pageable);
    }

    @Test
    void getByPatientIdMapsPrescriptionsForTargetPatientOnly() {
        PatientRepository patientRepository = mock(PatientRepository.class);
        PrescriptionRepository prescriptionRepository = mock(PrescriptionRepository.class);
        PrescriptionServiceImpl service = createService(patientRepository, prescriptionRepository);

        UUID patientId = UUID.randomUUID();
        UUID queueEntryId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID prescriptionId = UUID.randomUUID();

        Patient patient = mock(Patient.class);
        when(patient.getId()).thenReturn(patientId);
        when(patient.getFullName()).thenReturn("Asha Verma");
        when(patient.getPhone()).thenReturn("+919876543210");

        User doctor = mock(User.class);
        when(doctor.getId()).thenReturn(doctorId);
        when(doctor.getUsername()).thenReturn("dr.sharma");

        QueueEntry queueEntry = mock(QueueEntry.class);
        when(queueEntry.getId()).thenReturn(queueEntryId);
        when(queueEntry.getStatus()).thenReturn(QueueStatus.COMPLETED);

        Prescription prescription = Prescription.create(
                queueEntry,
                patient,
                doctor,
                "Viral fever",
                "Hydration and rest",
                LocalDate.of(2026, 12, 28)
        );
        ReflectionTestUtils.setField(prescription, "id", prescriptionId);

        Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "prescribedAt"));
        when(patientRepository.existsById(patientId)).thenReturn(true);
        when(prescriptionRepository.findByPatient_Id(patientId, pageable))
                .thenReturn(new PageImpl<>(List.of(prescription), pageable, 1));

        Page<PrescriptionResponse> result = service.getByPatientId(patientId, pageable);

        assertEquals(1, result.getTotalElements());
        PrescriptionResponse dto = result.getContent().get(0);
        assertEquals(prescriptionId, dto.id());
        assertEquals(patientId, dto.patientId());
        assertEquals(queueEntryId, dto.queueEntryId());
        assertEquals(doctorId, dto.doctorId());
        assertEquals("Asha Verma", dto.patientName());
        assertEquals("dr.sharma", dto.doctorName());
        assertEquals("Viral fever", dto.diagnosis());
        assertEquals(PrescriptionStatus.DRAFT, dto.status());
    }

    @Test
    void controllerEnforcesDoctorOnlyAuthorization() {
        PreAuthorize annotation = PatientPrescriptionController.class.getAnnotation(PreAuthorize.class);
        assertNotNull(annotation);
        assertEquals("hasRole('DOCTOR')", annotation.value());
    }
}
