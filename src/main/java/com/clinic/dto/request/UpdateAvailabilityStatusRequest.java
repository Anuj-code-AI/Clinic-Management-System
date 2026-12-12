package com.clinic.dto.request;


import jakarta.validation.constraints.NotNull;

public record UpdateAvailabilityStatusRequest(

        @NotNull(message = "Active status is required")
        Boolean active

) {}
