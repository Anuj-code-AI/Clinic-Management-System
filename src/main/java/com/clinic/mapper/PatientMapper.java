package com.clinic.mapper;

import com.clinic.dto.response.PatientResponse;
import com.clinic.dto.response.PatientSummaryResponse;
import com.clinic.model.entity.Patient;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PatientMapper {

    PatientResponse toResponse(Patient patient);

    PatientSummaryResponse toSummaryResponse(Patient patient);
}

