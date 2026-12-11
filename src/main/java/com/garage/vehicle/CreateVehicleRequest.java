package com.garage.vehicle;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateVehicleRequest(
        @NotBlank(message = "VIN is required")
        String vin,

        @NotBlank(message = "Make is required")
        String make,

        @NotBlank(message = "Model is required")
        String model,

        @NotNull(message = "Model year is required")
        Integer modelYear,

        @NotBlank(message = "Engine code is required")
        String engineCode,

        String gearboxCode,

        @NotNull(message = "Fuel type is required")
        FuelType fuelType,

        @NotNull(message = "Transmission type is required")
        TransmissionType transmissionType,

        @NotNull(message = "Current mileage is required")
        @Min(value = 0, message = "Current mileage cannot be negative")
        Integer currentMileageKm,

        DataOrigin dataOrigin
) {
}
