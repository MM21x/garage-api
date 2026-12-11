package com.garage.history;

import java.time.LocalDate;

import com.garage.vehicle.DataOrigin;

public record ServiceRecordResponse(
        Long id,
        Long vehicleId,
        String componentCode,
        LocalDate serviceDate,
        int mileageKm,
        DataOrigin dataOrigin
) {
    public static ServiceRecordResponse from(ServiceRecord record, Long vehicleId) {
        return new ServiceRecordResponse(
                record.getId(),
                vehicleId,
                record.getComponentCode(),
                record.getServiceDate(),
                record.getMileageKm(),
                record.getDataOrigin()
        );
    }
}
