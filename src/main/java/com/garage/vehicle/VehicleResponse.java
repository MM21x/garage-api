package com.garage.vehicle;

public record VehicleResponse(
        Long id,
        String vin,
        String make,
        String model,
        int modelYear,
        String engineCode,
        String gearboxCode,
        FuelType fuelType,
        TransmissionType transmissionType,
        int currentMileageKm,
        DataOrigin dataOrigin
) {
    public static VehicleResponse from(Vehicle vehicle) {
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getVin(),
                vehicle.getMake(),
                vehicle.getModel(),
                vehicle.getModelYear(),
                vehicle.getEngineCode(),
                vehicle.getGearboxCode(),
                vehicle.getFuelType(),
                vehicle.getTransmissionType(),
                vehicle.getCurrentMileageKm(),
                vehicle.getDataOrigin()
        );
    }
}
