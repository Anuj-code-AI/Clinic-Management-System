package com.clinic.model.entity;

import com.clinic.model.enums.ConsentType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "patient_consents")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PatientConsent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @Enumerated(EnumType.STRING)
    @Column(name = "consent_type", nullable = false, length = 50)
    private ConsentType consentType;

    @Column(name = "granted", nullable = false)
    private boolean granted;

    @Column(name = "recorded_by_user_id")
    private UUID recordedByUserId;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    public static PatientConsent create(
            Patient patient,
            ConsentType consentType,
            boolean granted,
            UUID recordedByUserId
    ) {
        PatientConsent consent = new PatientConsent();

        consent.patient = patient;
        consent.consentType = consentType;
        consent.granted = granted;
        consent.recordedByUserId = recordedByUserId;
        consent.recordedAt = Instant.now();

        return consent;
    }

}