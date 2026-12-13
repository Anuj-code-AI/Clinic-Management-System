package com.clinic.service;

import com.clinic.dto.request.WalkInRequest;
import com.clinic.dto.response.WalkInResponse;
import com.clinic.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;

public interface WalkInService {

    WalkInResponse registerWalkIn(
            WalkInRequest request,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    );

}
