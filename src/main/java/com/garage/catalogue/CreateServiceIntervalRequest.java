package com.garage.catalogue;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateServiceIntervalRequest(
        @NotBlank(message = "Profile key is required")
        String profileKey,

        @NotBlank(message = "Component code is required")
        String componentCode,

        @NotBlank(message = "Component name is required")
        String componentName,

        Integer everyKm,

        Integer everyMonths,

        @NotNull(message = "Severity is required")
        Severity severity,

        @NotBlank(message = "Source is required")
        String source,

        @NotNull(message = "Confidence is required")
        Confidence confidence
) {
}
