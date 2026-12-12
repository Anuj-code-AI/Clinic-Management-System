package com.clinic.mapper;

import com.clinic.dto.response.PatientConsentResponse;
import com.clinic.model.entity.PatientConsent;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PatientConsentMapper {

    @Mapping(source = "patient.id", target = "patientId")
    PatientConsentResponse toResponse(PatientConsent consent);
}
