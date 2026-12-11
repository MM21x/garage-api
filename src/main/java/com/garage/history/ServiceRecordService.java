package com.garage.history;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.garage.common.InvalidInputException;
import com.garage.common.ResourceNotFoundException;
import com.garage.vehicle.DataOrigin;
import com.garage.vehicle.Vehicle;
import com.garage.vehicle.VehicleRepository;

@Service
@Transactional
public class ServiceRecordService {

    private final VehicleRepository vehicleRepository;
    private final ServiceRecordRepository serviceRecordRepository;
    private final Clock clock;

    public ServiceRecordService(VehicleRepository vehicleRepository,
                                ServiceRecordRepository serviceRecordRepository,
                                Clock clock) {
        this.vehicleRepository = vehicleRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.clock = clock;
    }

    public ServiceRecord addRecord(Long vehicleId, CreateServiceRecordRequest request) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + vehicleId));

        LocalDate today = LocalDate.now(clock);
        if (request.serviceDate().isAfter(today)) {
            throw new InvalidInputException("Service date cannot be in the future");
        }
        if (request.mileageKm() < 0) {
            throw new InvalidInputException("Service mileage cannot be negative");
        }
        if (request.mileageKm() > vehicle.getCurrentMileageKm()) {
            throw new InvalidInputException(
                    "Service record mileage (" + request.mileageKm()
                            + " km) cannot exceed the vehicle's current mileage ("
                            + vehicle.getCurrentMileageKm() + " km). Update the vehicle's mileage first.");
        }

        // Check chronological consistency against existing records so mileage never goes backwards.
        List<ServiceRecord> existingRecords =
                serviceRecordRepository.findByVehicleIdOrderByServiceDateDesc(vehicleId);
        for (ServiceRecord existing : existingRecords) {
            if (existing.getServiceDate().isBefore(request.serviceDate())
                    && existing.getMileageKm() > request.mileageKm()) {
                throw new InvalidInputException(
                        "Mileage cannot go backwards: an earlier record on " + existing.getServiceDate()
                                + " already logged " + existing.getMileageKm() + " km, which is higher than "
                                + request.mileageKm() + " km on " + request.serviceDate());
            }
            if (existing.getServiceDate().isAfter(request.serviceDate())
                    && existing.getMileageKm() < request.mileageKm()) {
                throw new InvalidInputException(
                        "Mileage is inconsistent with later history: a newer record on "
                                + existing.getServiceDate() + " logged " + existing.getMileageKm()
                                + " km, which is lower than " + request.mileageKm() + " km on "
                                + request.serviceDate());
            }
        }

        String componentCode = request.componentCode().trim().toUpperCase(Locale.ROOT);
        DataOrigin origin = request.dataOrigin() != null ? request.dataOrigin() : DataOrigin.REAL;

        ServiceRecord record = new ServiceRecord(
                vehicle,
                componentCode,
                request.serviceDate(),
                request.mileageKm(),
                origin
        );
        return serviceRecordRepository.save(record);
    }

    @Transactional(readOnly = true)
    public List<ServiceRecord> listRecords(Long vehicleId) {
        if (!vehicleRepository.existsById(vehicleId)) {
            throw new ResourceNotFoundException("Vehicle not found with id: " + vehicleId);
        }
        return serviceRecordRepository.findByVehicleIdOrderByServiceDateDesc(vehicleId);
    }
}
