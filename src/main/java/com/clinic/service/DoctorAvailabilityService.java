package com.clinic.service;

import com.clinic.dto.request.DoctorAvailabilityRequest;
import com.clinic.dto.response.DoctorAvailabilityResponse;
import com.clinic.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.UUID;

public interface DoctorAvailabilityService {

    DoctorAvailabilityResponse createAvailability(
            DoctorAvailabilityRequest request,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    );

    List<DoctorAvailabilityResponse> getAllAvailability();

    DoctorAvailabilityResponse getAvailabilityById(UUID id);

    DoctorAvailabilityResponse updateAvailability(
            UUID id,
            DoctorAvailabilityRequest request,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    );

    DoctorAvailabilityResponse updateAvailabilityStatus(
            UUID id,
            Boolean active,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    );

    void deleteAvailability(
            UUID id,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    );
}