package com.garage.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.garage.common.DuplicateResourceException;
import com.garage.common.InvalidInputException;
import com.garage.vehicle.CreateVehicleRequest;
import com.garage.vehicle.DataOrigin;
import com.garage.vehicle.FuelType;
import com.garage.vehicle.TransmissionType;
import com.garage.vehicle.Vehicle;
import com.garage.vehicle.VehicleService;

@SpringBootTest
@Transactional
class VehicleAndHistoryValidationTest {

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private ServiceRecordService serviceRecordService;

    private Vehicle createSampleVehicle(String vin, int mileageKm) {
        return vehicleService.createVehicle(new CreateVehicleRequest(
                vin, "Audi", "A5", 2016, "csua", "pne",
                FuelType.DIESEL, TransmissionType.MANUAL, mileageKm, DataOrigin.REAL));
    }

    @Test
    void rejectsDuplicateVin() {
        createSampleVehicle("WAUZZZ8T0GA000101", 170000);

        assertThrows(DuplicateResourceException.class,
                () -> createSampleVehicle("wauzzz8t0ga000101", 171000));
    }

    @Test
    void rejectsBackwardsOdometerUpdate() {
        Vehicle car = createSampleVehicle("WAUZZZ8T0GA000102", 178500);

        InvalidInputException ex = assertThrows(InvalidInputException.class,
                () -> vehicleService.updateMileage(car.getId(), 170000));
        assertTrue(ex.getMessage().toLowerCase().contains("backwards"));
    }

    @Test
    void rejectsServiceRecordMileageHigherThanVehicleCurrentMileage() {
        Vehicle car = createSampleVehicle("WAUZZZ8T0GA000103", 150000);

        assertThrows(InvalidInputException.class, () -> serviceRecordService.addRecord(
                car.getId(),
                new CreateServiceRecordRequest("OIL_CHANGE", LocalDate.of(2026, 1, 10), 155000, DataOrigin.REAL)));
    }

    @Test
    void rejectsServiceRecordThatGoesBackwardsComparedToEarlierRecord() {
        Vehicle car = createSampleVehicle("WAUZZZ8T0GA000104", 180000);

        serviceRecordService.addRecord(car.getId(),
                new CreateServiceRecordRequest("OIL_CHANGE", LocalDate.of(2025, 1, 10), 160000, DataOrigin.REAL));

        InvalidInputException ex = assertThrows(InvalidInputException.class, () -> serviceRecordService.addRecord(
                car.getId(),
                new CreateServiceRecordRequest("AIR_FILTER", LocalDate.of(2026, 1, 10), 155000, DataOrigin.REAL)));
        assertTrue(ex.getMessage().toLowerCase().contains("backwards"));
    }

    @Test
    void rejectsOlderServiceRecordWithHigherMileageThanNewerRecord() {
        Vehicle car = createSampleVehicle("WAUZZZ8T0GA000105", 180000);

        serviceRecordService.addRecord(car.getId(),
                new CreateServiceRecordRequest("OIL_CHANGE", LocalDate.of(2026, 1, 10), 170000, DataOrigin.REAL));

        assertThrows(InvalidInputException.class, () -> serviceRecordService.addRecord(
                car.getId(),
                new CreateServiceRecordRequest("FUEL_FILTER", LocalDate.of(2025, 1, 10), 175000, DataOrigin.REAL)));
    }

    @Test
    void rejectsFutureServiceDate() {
        Vehicle car = createSampleVehicle("WAUZZZ8T0GA000106", 120000);

        assertThrows(InvalidInputException.class, () -> serviceRecordService.addRecord(
                car.getId(),
                new CreateServiceRecordRequest("OIL_CHANGE", LocalDate.now().plusDays(5), 120000, DataOrigin.REAL)));
    }

    @Test
    void normalizesEngineAndGearboxCodesToUppercase() {
        Vehicle car = createSampleVehicle("WAUZZZ8T0GA000107", 120000);
        assertEquals("CSUA", car.getEngineCode());
        assertEquals("PNE", car.getGearboxCode());
    }
}
