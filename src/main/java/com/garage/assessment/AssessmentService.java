package com.garage.assessment;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.garage.catalogue.KnownIssue;
import com.garage.catalogue.KnownIssueRepository;
import com.garage.catalogue.ServiceInterval;
import com.garage.catalogue.ServiceIntervalRepository;
import com.garage.common.ResourceNotFoundException;
import com.garage.history.ServiceRecord;
import com.garage.history.ServiceRecordRepository;
import com.garage.vehicle.Vehicle;
import com.garage.vehicle.VehicleRepository;

@Service
@Transactional(readOnly = true)
public class AssessmentService {

    // Flag an item as DUE_SOON when within 2 months of its time limit
    private static final long DUE_SOON_MONTHS = 2;

    // Flag a known issue early when the car is within 15,000 km of the typical failure window
    private static final int ISSUE_APPROACHING_KM = 15000;

    // A replacement done within 20,000 km before the typical window counts as addressing the issue
    private static final int ADDRESSED_BUFFER_KM = 20000;

    private final VehicleRepository vehicleRepository;
    private final ServiceRecordRepository serviceRecordRepository;
    private final ServiceIntervalRepository serviceIntervalRepository;
    private final KnownIssueRepository knownIssueRepository;
    private final Clock clock;

    public AssessmentService(VehicleRepository vehicleRepository,
                             ServiceRecordRepository serviceRecordRepository,
                             ServiceIntervalRepository serviceIntervalRepository,
                             KnownIssueRepository knownIssueRepository,
                             Clock clock) {
        this.vehicleRepository = vehicleRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.serviceIntervalRepository = serviceIntervalRepository;
        this.knownIssueRepository = knownIssueRepository;
        this.clock = clock;
    }

    public VehicleAssessment assessVehicle(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + vehicleId));

        List<String> profileKeys = resolveProfileKeys(vehicle);
        List<ServiceInterval> intervals = serviceIntervalRepository.findByProfileKeyIn(profileKeys);
        List<KnownIssue> knownIssues = knownIssueRepository.findByProfileKeyIn(profileKeys);
        List<ServiceRecord> records = serviceRecordRepository.findByVehicleIdOrderByServiceDateDesc(vehicleId);

        return evaluate(vehicle, intervals, knownIssues, records, LocalDate.now(clock));
    }

    // Pure calculation method so unit tests can verify every rule without needing a database.
    public VehicleAssessment evaluate(Vehicle vehicle,
                                      List<ServiceInterval> intervals,
                                      List<KnownIssue> knownIssues,
                                      List<ServiceRecord> records,
                                      LocalDate today) {
        Map<String, ServiceRecord> latestByComponent = indexLatestRecords(records);

        List<DueItem> dueItems = new ArrayList<>();
        int withHistory = 0;

        for (ServiceInterval interval : intervals) {
            ServiceRecord latest = latestByComponent.get(interval.getComponentCode());
            if (latest != null) {
                withHistory++;
                dueItems.add(evaluateWithHistory(vehicle, interval, latest, today));
            } else {
                dueItems.add(evaluateWithoutHistory(vehicle, interval, today));
            }
        }

        dueItems.sort(Comparator
                .comparing(DueItem::status)
                .thenComparing(DueItem::severity)
                .thenComparing(DueItem::componentName));

        List<FlaggedIssue> flaggedIssues = new ArrayList<>();
        for (KnownIssue issue : knownIssues) {
            FlaggedIssue flagged = evaluateKnownIssue(vehicle, issue, latestByComponent.get(issue.getComponentCode()));
            if (flagged != null) {
                flaggedIssues.add(flagged);
            }
        }

        flaggedIssues.sort(Comparator
                .comparing(FlaggedIssue::status)
                .thenComparing(FlaggedIssue::severity)
                .thenComparing(FlaggedIssue::typicalFromKm));

        int totalTracked = intervals.size();
        boolean limitedHistory = totalTracked > 0 && withHistory < totalTracked;
        String summaryNote = buildSummaryNote(vehicle, totalTracked, withHistory, dueItems, flaggedIssues);

        return new VehicleAssessment(
                vehicle.getId(),
                vehicle.getVin(),
                vehicle.getMake(),
                vehicle.getModel(),
                vehicle.getModelYear(),
                vehicle.getCurrentMileageKm(),
                today,
                limitedHistory,
                withHistory,
                totalTracked,
                summaryNote,
                dueItems,
                flaggedIssues
        );
    }

    private List<String> resolveProfileKeys(Vehicle vehicle) {
        List<String> keys = new ArrayList<>();
        keys.add(vehicle.getEngineCode());
        if (vehicle.getGearboxCode() != null && !vehicle.getGearboxCode().isBlank()) {
            keys.add(vehicle.getGearboxCode());
        }
        return keys;
    }

    private Map<String, ServiceRecord> indexLatestRecords(List<ServiceRecord> records) {
        Map<String, ServiceRecord> latest = new HashMap<>();
        for (ServiceRecord record : records) {
            ServiceRecord existing = latest.get(record.getComponentCode());
            if (existing == null
                    || record.getServiceDate().isAfter(existing.getServiceDate())
                    || (record.getServiceDate().isEqual(existing.getServiceDate())
                        && record.getMileageKm() > existing.getMileageKm())) {
                latest.put(record.getComponentCode(), record);
            }
        }
        return latest;
    }

    private DueItem evaluateWithHistory(Vehicle vehicle, ServiceInterval interval,
                                        ServiceRecord latest, LocalDate today) {
        int kmSince = Math.max(0, vehicle.getCurrentMileageKm() - latest.getMileageKm());
        long monthsSince = Math.max(0, ChronoUnit.MONTHS.between(latest.getServiceDate(), today));

        Integer kmRemaining = interval.getEveryKm() != null
                ? interval.getEveryKm() - kmSince
                : null;
        Long monthsRemaining = interval.getEveryMonths() != null
                ? interval.getEveryMonths() - monthsSince
                : null;

        DueStatus kmStatus = DueStatus.OK;
        if (kmRemaining != null) {
            int dueSoonKm = dueSoonThresholdKm(interval.getEveryKm());
            if (kmRemaining <= 0) {
                kmStatus = DueStatus.OVERDUE;
            } else if (kmRemaining <= dueSoonKm) {
                kmStatus = DueStatus.DUE_SOON;
            }
        }

        DueStatus timeStatus = DueStatus.OK;
        if (monthsRemaining != null) {
            if (monthsRemaining <= 0) {
                timeStatus = DueStatus.OVERDUE;
            } else if (monthsRemaining <= DUE_SOON_MONTHS) {
                timeStatus = DueStatus.DUE_SOON;
            }
        }

        // Whichever comes first (mileage or time) determines the overall status.
        DueStatus status = moreUrgent(kmStatus, timeStatus);
        String reason = buildHistoryReason(status, kmRemaining, monthsRemaining, interval);

        return new DueItem(
                interval.getComponentCode(),
                interval.getComponentName(),
                status,
                interval.getSeverity(),
                true,
                latest.getServiceDate(),
                latest.getMileageKm(),
                kmSince,
                kmRemaining,
                monthsSince,
                monthsRemaining,
                interval.getSource(),
                interval.getConfidence(),
                reason
        );
    }

    private DueItem evaluateWithoutHistory(Vehicle vehicle, ServiceInterval interval, LocalDate today) {
        int currentKm = vehicle.getCurrentMileageKm();
        LocalDate approximateStart = LocalDate.of(vehicle.getModelYear(), 1, 1);
        long carAgeMonths = Math.max(0, ChronoUnit.MONTHS.between(approximateStart, today));

        Integer kmRemaining = interval.getEveryKm() != null
                ? interval.getEveryKm() - currentKm
                : null;
        Long monthsRemaining = interval.getEveryMonths() != null
                ? interval.getEveryMonths() - carAgeMonths
                : null;

        DueStatus kmStatus = DueStatus.OK;
        if (kmRemaining != null) {
            int dueSoonKm = dueSoonThresholdKm(interval.getEveryKm());
            if (kmRemaining <= 0) {
                kmStatus = DueStatus.UNKNOWN_HISTORY;
            } else if (kmRemaining <= dueSoonKm) {
                kmStatus = DueStatus.DUE_SOON;
            }
        }

        DueStatus timeStatus = DueStatus.OK;
        if (monthsRemaining != null) {
            if (monthsRemaining <= 0) {
                timeStatus = DueStatus.UNKNOWN_HISTORY;
            } else if (monthsRemaining <= DUE_SOON_MONTHS) {
                timeStatus = DueStatus.DUE_SOON;
            }
        }

        DueStatus status = moreUrgent(kmStatus, timeStatus);
        String reason = buildNoHistoryReason(status, currentKm, carAgeMonths, interval, kmRemaining, monthsRemaining);

        return new DueItem(
                interval.getComponentCode(),
                interval.getComponentName(),
                status,
                interval.getSeverity(),
                false,
                null,
                null,
                null,
                kmRemaining,
                null,
                monthsRemaining,
                interval.getSource(),
                interval.getConfidence(),
                reason
        );
    }

    private FlaggedIssue evaluateKnownIssue(Vehicle vehicle, KnownIssue issue, ServiceRecord latestRecord) {
        int currentKm = vehicle.getCurrentMileageKm();
        int fromKm = issue.getTypicalFromKm();
        Integer toKm = issue.getTypicalToKm();

        // Don't flag issues that are still far away in mileage.
        if (currentKm < fromKm - ISSUE_APPROACHING_KM) {
            return null;
        }

        // If a record shows this component was already serviced near or inside the window, note it clearly.
        if (latestRecord != null && latestRecord.getMileageKm() >= Math.max(0, fromKm - ADDRESSED_BUFFER_KM)) {
            String reason = "Previously recorded on " + latestRecord.getServiceDate()
                    + " at " + latestRecord.getMileageKm() + " km; verify receipt details.";
            return new FlaggedIssue(
                    issue.getComponentCode(),
                    issue.getTitle(),
                    issue.getDescription(),
                    IssueFlagStatus.RECENTLY_ADDRESSED,
                    issue.getSeverity(),
                    fromKm,
                    toKm,
                    latestRecord.getServiceDate(),
                    latestRecord.getMileageKm(),
                    issue.getSource(),
                    issue.getConfidence(),
                    reason
            );
        }

        IssueFlagStatus status;
        String reason;
        if (currentKm < fromKm) {
            status = IssueFlagStatus.WATCH_SOON;
            reason = "Approaching typical mileage window (" + fromKm + " km); "
                    + (fromKm - currentKm) + " km away.";
        } else if (toKm == null || currentKm <= toKm) {
            status = IssueFlagStatus.CHECK_NOW;
            reason = "Car is at " + currentKm + " km, inside the typical problem window ("
                    + formatRange(fromKm, toKm) + ") with no repair record on file.";
        } else {
            status = IssueFlagStatus.CHECK_PAST_WINDOW;
            reason = "Car is past the typical problem window (" + formatRange(fromKm, toKm)
                    + ") with no repair record on file; verify if already replaced.";
        }

        return new FlaggedIssue(
                issue.getComponentCode(),
                issue.getTitle(),
                issue.getDescription(),
                status,
                issue.getSeverity(),
                fromKm,
                toKm,
                latestRecord != null ? latestRecord.getServiceDate() : null,
                latestRecord != null ? latestRecord.getMileageKm() : null,
                issue.getSource(),
                issue.getConfidence(),
                reason
        );
    }

    private int dueSoonThresholdKm(int everyKm) {
        int fifteenPercent = (int) Math.round(everyKm * 0.15);
        return Math.min(10000, Math.max(1000, fifteenPercent));
    }

    private DueStatus moreUrgent(DueStatus a, DueStatus b) {
        return a.ordinal() <= b.ordinal() ? a : b;
    }

    private String buildHistoryReason(DueStatus status, Integer kmRemaining,
                                      Long monthsRemaining, ServiceInterval interval) {
        if (status == DueStatus.OVERDUE) {
            List<String> parts = new ArrayList<>();
            if (kmRemaining != null && kmRemaining <= 0) {
                parts.add("overdue by " + Math.abs(kmRemaining) + " km");
            }
            if (monthsRemaining != null && monthsRemaining <= 0) {
                parts.add("overdue by " + Math.abs(monthsRemaining) + " months");
            }
            return "Service is " + String.join(" and ", parts) + ".";
        }
        if (status == DueStatus.DUE_SOON) {
            List<String> parts = new ArrayList<>();
            if (kmRemaining != null && kmRemaining <= dueSoonThresholdKm(interval.getEveryKm())) {
                parts.add(kmRemaining + " km remaining");
            }
            if (monthsRemaining != null && monthsRemaining <= DUE_SOON_MONTHS) {
                parts.add(monthsRemaining + " months remaining");
            }
            return "Due soon (" + String.join(", ", parts) + ").";
        }
        return "Within service interval.";
    }

    private String buildNoHistoryReason(DueStatus status, int currentKm, long carAgeMonths,
                                        ServiceInterval interval, Integer kmRemaining, Long monthsRemaining) {
        if (status == DueStatus.UNKNOWN_HISTORY) {
            return "No service record on file. At " + currentKm + " km and ~" + carAgeMonths
                    + " months old, this item has passed its standard interval — check receipts or inspect.";
        }
        if (status == DueStatus.DUE_SOON) {
            return "No prior service record on file; approaching first scheduled interval ("
                    + describeRemaining(kmRemaining, monthsRemaining) + ").";
        }
        return "No prior service record on file, but vehicle has not reached its first scheduled interval ("
                + describeRemaining(kmRemaining, monthsRemaining) + ").";
    }

    private String describeRemaining(Integer kmRemaining, Long monthsRemaining) {
        List<String> parts = new ArrayList<>();
        if (kmRemaining != null) {
            parts.add(kmRemaining + " km left");
        }
        if (monthsRemaining != null) {
            parts.add(monthsRemaining + " months left");
        }
        return String.join(", ", parts);
    }

    private String formatRange(int fromKm, Integer toKm) {
        return toKm != null ? fromKm + "-" + toKm + " km" : fromKm + "+ km";
    }

    private String buildSummaryNote(Vehicle vehicle, int totalTracked, int withHistory,
                                    List<DueItem> dueItems, List<FlaggedIssue> flaggedIssues) {
        if (totalTracked == 0) {
            return "No service schedule profile found in the database for engine code '"
                    + vehicle.getEngineCode() + "'. Add intervals via POST /api/catalogue/intervals.";
        }

        long overdueCount = dueItems.stream().filter(i -> i.status() == DueStatus.OVERDUE).count();
        long unknownCount = dueItems.stream().filter(i -> i.status() == DueStatus.UNKNOWN_HISTORY).count();
        long dueSoonCount = dueItems.stream().filter(i -> i.status() == DueStatus.DUE_SOON).count();
        long activeIssues = flaggedIssues.stream()
                .filter(i -> i.status() != IssueFlagStatus.RECENTLY_ADDRESSED)
                .count();

        StringBuilder note = new StringBuilder();
        note.append(overdueCount).append(" overdue, ")
                .append(dueSoonCount).append(" due soon, ")
                .append(unknownCount).append(" unverified (no history), ")
                .append(activeIssues).append(" known issue(s) to check.");

        if (withHistory < totalTracked) {
            note.append(" Limited history (").append(withHistory).append(" of ")
                    .append(totalTracked).append(" scheduled items recorded); missing items estimated from total mileage and model year.");
        }
        return note.toString();
    }
}
