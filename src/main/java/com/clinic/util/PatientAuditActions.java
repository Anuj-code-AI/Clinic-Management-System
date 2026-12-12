package com.clinic.util;

public final class PatientAuditActions {

    private PatientAuditActions() {}

    public static final String PATIENT_CREATED = "PATIENT_CREATED";
    public static final String PATIENT_VIEWED = "PATIENT_VIEWED";
    public static final String PATIENT_SEARCHED = "PATIENT_SEARCHED";
    public static final String PATIENT_UPDATED = "PATIENT_UPDATED";
    public static final String PATIENT_DEACTIVATED = "PATIENT_DEACTIVATED";
    public static final String PATIENT_ACTIVATED = "PATIENT_ACTIVATED";

    public static final String CONSENT_GRANTED = "CONSENT_GRANTED";
    public static final String CONSENT_WITHDRAWN = "CONSENT_WITHDRAWN";
    public static final String CONSENT_HISTORY_VIEWED = "CONSENT_HISTORY_VIEWED";
}