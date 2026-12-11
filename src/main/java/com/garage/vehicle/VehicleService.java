package com.garage.vehicle;

import java.time.Clock;
import java.time.Year;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.garage.common.DuplicateResourceException;
import com.garage.common.InvalidInputException;
import com.garage.common.ResourceNotFoundException;

@Service
@Transactional
public class VehicleService {

    private static final int MIN_MODEL_YEAR = 1950;

    private final VehicleRepository vehicleRepository;
    private final Clock clock;

    public VehicleService(VehicleRepository vehicleRepository, Clock clock) {
        this.vehicleRepository = vehicleRepository;
        this.clock = clock;
    }

    public Vehicle createVehicle(CreateVehicleRequest request) {
        String vin = VinValidator.validateAndNormalize(request.vin());
        if (vehicleRepository.findByVin(vin).isPresent()) {
            throw new DuplicateResourceException("A vehicle with VIN " + vin + " already exists");
        }

        int maxModelYear = Year.now(clock).getValue() + 1;
        if (request.modelYear() < MIN_MODEL_YEAR || request.modelYear() > maxModelYear) {
            throw new InvalidInputException(
                    "Model year must be between " + MIN_MODEL_YEAR + " and " + maxModelYear);
        }
        if (request.currentMileageKm() < 0) {
            throw new InvalidInputException("Current mileage cannot be negative");
        }

        String engineCode = request.engineCode().trim().toUpperCase(Locale.ROOT);
        String gearboxCode = request.gearboxCode() != null && !request.gearboxCode().isBlank()
                ? request.gearboxCode().trim().toUpperCase(Locale.ROOT)
                : null;

        DataOrigin origin = request.dataOrigin() != null ? request.dataOrigin() : DataOrigin.REAL;

        Vehicle vehicle = new Vehicle(
                vin,
                request.make().trim(),
                request.model().trim(),
                request.modelYear(),
                engineCode,
                gearboxCode,
                request.fuelType(),
                request.transmissionType(),
                request.currentMileageKm(),
                origin
        );
        return vehicleRepository.save(vehicle);
    }

    @Transactional(readOnly = true)
    public List<Vehicle> listVehicles() {
        return vehicleRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Vehicle getVehicle(Long id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + id));
    }

    public Vehicle updateMileage(Long id, int newMileageKm) {
        if (newMileageKm < 0) {
            throw new InvalidInputException("Mileage cannot be negative");
        }
        Vehicle vehicle = getVehicle(id);
        if (newMileageKm < vehicle.getCurrentMileageKm()) {
            throw new InvalidInputException(
                    "Mileage cannot go backwards: current reading is " + vehicle.getCurrentMileageKm()
                            + " km, received " + newMileageKm + " km");
        }
        vehicle.setCurrentMileageKm(newMileageKm);
        return vehicleRepository.save(vehicle);
    }
}
