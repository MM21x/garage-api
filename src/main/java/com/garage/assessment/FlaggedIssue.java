package com.garage.assessment;

import java.time.LocalDate;

import com.garage.catalogue.Confidence;
import com.garage.catalogue.Severity;

public record FlaggedIssue(
        String componentCode,
        String title,
        String description,
        IssueFlagStatus status,
        Severity severity,
        int typicalFromKm,
        Integer typicalToKm,
        LocalDate lastAddressedDate,
        Integer lastAddressedMileageKm,
        String source,
        Confidence confidence,
        String reason
) {
}
