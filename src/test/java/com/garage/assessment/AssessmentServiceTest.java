package com.garage.assessment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.garage.catalogue.Confidence;
import com.garage.catalogue.KnownIssue;
import com.garage.catalogue.ServiceInterval;
import com.garage.catalogue.Severity;
import com.garage.history.ServiceRecord;
import com.garage.vehicle.DataOrigin;
import com.garage.vehicle.FuelType;
import com.garage.vehicle.TransmissionType;
import com.garage.vehicle.Vehicle;

class AssessmentServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 11);

    private final AssessmentService service = new AssessmentService(
            null, null, null, null,
            Clock.fixed(Instant.parse("2026-12-11T12:00:00Z"), ZoneOffset.UTC));

    private Vehicle sampleVehicle(int modelYear, int mileageKm) {
        return new Vehicle("WAUZZZ8T0GA000010", "Audi", "A5", modelYear,
                "CSUA", "PNE", FuelType.DIESEL, TransmissionType.MANUAL,
                mileageKm, DataOrigin.SAMPLE);
    }

    @Test
    void marksItemOverdueByMileage() {
        Vehicle car = sampleVehicle(2016, 178500);
        ServiceInterval oil = new ServiceInterval("CSUA", "OIL_CHANGE", "Engine oil and filter",
                15000, 12, Severity.RELIABILITY, "Audi fixed service schedule", Confidence.HIGH);
        ServiceRecord lastOil = new ServiceRecord(car, "OIL_CHANGE",
                LocalDate.of(2026, 6, 1), 160000, DataOrigin.REAL);

        VehicleAssessment result = service.evaluate(car, List.of(oil), List.of(), List.of(lastOil), TODAY);

        DueItem item = result.dueItems().get(0);
        assertEquals(DueStatus.OVERDUE, item.status());
        assertEquals(18500, item.kmSinceLastService());
        assertEquals(-3500, item.kmRemaining());
        assertEquals("Audi fixed service schedule", item.source());
        assertEquals(Confidence.HIGH, item.confidence());
        assertFalse(result.limitedHistory());
    }

    @Test
    void marksItemOverdueByTimeEvenWhenMileageIsLow() {
        Vehicle car = sampleVehicle(2016, 165000);
        ServiceInterval brakeFluid = new ServiceInterval("CSUA", "BRAKE_FLUID", "Brake fluid flush",
                null, 24, Severity.SAFETY, "Audi service schedule", Confidence.HIGH);
        ServiceRecord lastFlush = new ServiceRecord(car, "BRAKE_FLUID",
                LocalDate.of(2024, 10, 1), 162000, DataOrigin.REAL);

        VehicleAssessment result = service.evaluate(car, List.of(brakeFluid), List.of(), List.of(lastFlush), TODAY);

        DueItem item = result.dueItems().get(0);
        assertEquals(DueStatus.OVERDUE, item.status());
        assertEquals(26L, item.monthsSinceLastService());
        assertEquals(-2L, item.monthsRemaining());
    }

    @Test
    void marksItemDueSoonWhenApproachingInterval() {
        Vehicle car = sampleVehicle(2016, 173500);
        ServiceInterval oil = new ServiceInterval("CSUA", "OIL_CHANGE", "Engine oil and filter",
                15000, 12, Severity.RELIABILITY, "Audi service schedule", Confidence.HIGH);
        ServiceRecord lastOil = new ServiceRecord(car, "OIL_CHANGE",
                LocalDate.of(2026, 5, 1), 160000, DataOrigin.REAL);

        VehicleAssessment result = service.evaluate(car, List.of(oil), List.of(), List.of(lastOil), TODAY);

        assertEquals(DueStatus.DUE_SOON, result.dueItems().get(0).status());
        assertEquals(1500, result.dueItems().get(0).kmRemaining());
    }

    @Test
    void handlesLimitedHistorySensiblyForHighMileageCar() {
        Vehicle car = sampleVehicle(2016, 178500);
        ServiceInterval oil = new ServiceInterval("CSUA", "OIL_CHANGE", "Engine oil and filter",
                15000, 12, Severity.RELIABILITY, "Audi service schedule", Confidence.HIGH);
        ServiceInterval timingBelt = new ServiceInterval("CSUA", "TIMING_BELT", "Timing belt",
                210000, 84, Severity.SAFETY, "Audi schedule", Confidence.MEDIUM);
        // Only oil change is recorded; timing belt has no record and the car is 10 years old
        ServiceRecord lastOil = new ServiceRecord(car, "OIL_CHANGE",
                LocalDate.of(2026, 9, 1), 175000, DataOrigin.REAL);

        VehicleAssessment result = service.evaluate(
                car, List.of(oil, timingBelt), List.of(), List.of(lastOil), TODAY);

        assertTrue(result.limitedHistory());
        assertEquals(1, result.componentsWithHistory());
        assertEquals(2, result.totalTrackedComponents());

        // Timing belt has no history and is older than 84 months, so it should sort first as UNKNOWN_HISTORY
        assertEquals("TIMING_BELT", result.dueItems().get(0).componentCode());
        assertEquals(DueStatus.UNKNOWN_HISTORY, result.dueItems().get(0).status());
        assertFalse(result.dueItems().get(0).historyAvailable());

        assertEquals("OIL_CHANGE", result.dueItems().get(1).componentCode());
        assertEquals(DueStatus.OK, result.dueItems().get(1).status());
    }

    @Test
    void doesNotFalseAlarmOnLowMileageNewCarWithoutHistory() {
        Vehicle newCar = sampleVehicle(2026, 5000);
        ServiceInterval oil = new ServiceInterval("CSUA", "OIL_CHANGE", "Engine oil and filter",
                15000, 12, Severity.RELIABILITY, "Audi service schedule", Confidence.HIGH);

        VehicleAssessment result = service.evaluate(newCar, List.of(oil), List.of(), List.of(), TODAY);

        // 5,000 km with 10,000 km left, but ~11 months into 2026 -> DUE_SOON by age, not UNKNOWN_HISTORY
        DueItem item = result.dueItems().get(0);
        assertEquals(DueStatus.DUE_SOON, item.status());
        assertFalse(item.historyAvailable());
        assertEquals(10000, item.kmRemaining());
    }

    @Test
    void flagsKnownIssuesAtCurrentMileageWithSourceAndConfidence() {
        Vehicle car = sampleVehicle(2016, 150000);
        KnownIssue activeIssue = new KnownIssue("CSUA", "WATER_PUMP", "Water pump sleeve sticking",
                "Check coolant temperature under load.", 100000, 180000,
                Severity.RELIABILITY, "VAG independent specialist reports", Confidence.HIGH);
        KnownIssue upcomingIssue = new KnownIssue("CSUA", "DPF", "DPF ash loading",
                "Check ash load via OBD.", 160000, null,
                Severity.RELIABILITY, "Diesel specialist guidance", Confidence.MEDIUM);
        KnownIssue farAwayIssue = new KnownIssue("CSUA", "TURBO", "Turbo actuator wear",
                "Inspect boost actuator.", 250000, null,
                Severity.RELIABILITY, "Owner reports", Confidence.LOW);

        VehicleAssessment result = service.evaluate(
                car, List.of(), List.of(activeIssue, upcomingIssue, farAwayIssue), List.of(), TODAY);

        assertEquals(2, result.flaggedIssues().size());

        FlaggedIssue first = result.flaggedIssues().get(0);
        assertEquals("WATER_PUMP", first.componentCode());
        assertEquals(IssueFlagStatus.CHECK_NOW, first.status());
        assertEquals("VAG independent specialist reports", first.source());
        assertEquals(Confidence.HIGH, first.confidence());

        FlaggedIssue second = result.flaggedIssues().get(1);
        assertEquals("DPF", second.componentCode());
        assertEquals(IssueFlagStatus.WATCH_SOON, second.status());
    }

    @Test
    void marksKnownIssueAsRecentlyAddressedWhenRecordExists() {
        Vehicle car = sampleVehicle(2016, 155000);
        KnownIssue waterPump = new KnownIssue("CSUA", "WATER_PUMP", "Water pump sleeve sticking",
                "Check coolant temperature under load.", 100000, 180000,
                Severity.RELIABILITY, "VAG independent specialist reports", Confidence.HIGH);
        ServiceRecord replaced = new ServiceRecord(car, "WATER_PUMP",
                LocalDate.of(2025, 4, 15), 140000, DataOrigin.REAL);

        VehicleAssessment result = service.evaluate(
                car, List.of(), List.of(waterPump), List.of(replaced), TODAY);

        assertEquals(1, result.flaggedIssues().size());
        assertEquals(IssueFlagStatus.RECENTLY_ADDRESSED, result.flaggedIssues().get(0).status());
        assertEquals(140000, result.flaggedIssues().get(0).lastAddressedMileageKm());
    }
}
