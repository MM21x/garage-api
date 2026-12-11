package com.garage.assessment;

import java.time.LocalDate;

import com.garage.catalogue.Confidence;
import com.garage.catalogue.Severity;

public record DueItem(
        String componentCode,
        String componentName,
        DueStatus status,
        Severity severity,
        boolean historyAvailable,
        LocalDate lastDoneDate,
        Integer lastDoneMileageKm,
        Integer kmSinceLastService,
        Integer kmRemaining,
        Long monthsSinceLastService,
        Long monthsRemaining,
        String source,
        Confidence confidence,
        String reason
) {
}
