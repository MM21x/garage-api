package com.garage.assessment;

import java.time.LocalDate;
import java.util.List;

public record VehicleAssessment(
        Long vehicleId,
        String vin,
        String make,
        String model,
        int modelYear,
        int currentMileageKm,
        LocalDate assessedOn,
        boolean limitedHistory,
        int componentsWithHistory,
        int totalTrackedComponents,
        String summaryNote,
        List<DueItem> dueItems,
        List<FlaggedIssue> flaggedIssues
) {
}
