package com.clinic.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelQueueRequest(
        @NotBlank
        @Size(max = 500)
        String reason
) {}
