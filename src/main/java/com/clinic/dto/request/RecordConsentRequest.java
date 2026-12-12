package com.clinic.dto.request;

import com.clinic.model.enums.ConsentType;
import jakarta.validation.constraints.NotNull;

public record RecordConsentRequest(

        @NotNull
        ConsentType consentType,

        @NotNull
        Boolean granted

) {}
