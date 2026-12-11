package com.garage.vehicle;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateMileageRequest(
        @NotNull(message = "Mileage is required")
        @Min(value = 0, message = "Mileage cannot be negative")
        Integer currentMileageKm
) {
}
