package com.garage.history;

import java.time.LocalDate;

import com.garage.vehicle.DataOrigin;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateServiceRecordRequest(
        @NotBlank(message = "Component code is required")
        String componentCode,

        @NotNull(message = "Service date is required")
        LocalDate serviceDate,

        @NotNull(message = "Mileage is required")
        @Min(value = 0, message = "Mileage cannot be negative")
        Integer mileageKm,

        DataOrigin dataOrigin
) {
}
