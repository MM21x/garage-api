package com.garage.catalogue;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateKnownIssueRequest(
        @NotBlank(message = "Profile key is required")
        String profileKey,

        @NotBlank(message = "Component code is required")
        String componentCode,

        @NotBlank(message = "Title is required")
        String title,

        @NotBlank(message = "Description is required")
        String description,

        @NotNull(message = "typicalFromKm is required")
        @Min(value = 0, message = "typicalFromKm must be zero or positive")
        Integer typicalFromKm,

        Integer typicalToKm,

        @NotNull(message = "Severity is required")
        Severity severity,

        @NotBlank(message = "Source is required")
        String source,

        @NotNull(message = "Confidence is required")
        Confidence confidence
) {
}
