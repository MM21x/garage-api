package com.garage.catalogue;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CatalogueService {

    private final ServiceIntervalRepository serviceIntervalRepository;
    private final KnownIssueRepository knownIssueRepository;

    public CatalogueService(ServiceIntervalRepository serviceIntervalRepository,
                            KnownIssueRepository knownIssueRepository) {
        this.serviceIntervalRepository = serviceIntervalRepository;
        this.knownIssueRepository = knownIssueRepository;
    }

    @Transactional(readOnly = true)
    public List<ServiceInterval> listIntervals(String profileKey) {
        if (profileKey != null && !profileKey.isBlank()) {
            return serviceIntervalRepository.findByProfileKey(profileKey.trim().toUpperCase(Locale.ROOT));
        }
        return serviceIntervalRepository.findAll();
    }

    public ServiceInterval addInterval(CreateServiceIntervalRequest request) {
        ServiceInterval interval = new ServiceInterval(
                request.profileKey().trim().toUpperCase(Locale.ROOT),
                request.componentCode().trim().toUpperCase(Locale.ROOT),
                request.componentName().trim(),
                request.everyKm(),
                request.everyMonths(),
                request.severity(),
                request.source().trim(),
                request.confidence()
        );
        return serviceIntervalRepository.save(interval);
    }

    @Transactional(readOnly = true)
    public List<KnownIssue> listKnownIssues(String profileKey) {
        if (profileKey != null && !profileKey.isBlank()) {
            return knownIssueRepository.findByProfileKey(profileKey.trim().toUpperCase(Locale.ROOT));
        }
        return knownIssueRepository.findAll();
    }

    public KnownIssue addKnownIssue(CreateKnownIssueRequest request) {
        KnownIssue issue = new KnownIssue(
                request.profileKey().trim().toUpperCase(Locale.ROOT),
                request.componentCode().trim().toUpperCase(Locale.ROOT),
                request.title().trim(),
                request.description().trim(),
                request.typicalFromKm(),
                request.typicalToKm(),
                request.severity(),
                request.source().trim(),
                request.confidence()
        );
        return knownIssueRepository.save(issue);
    }
}
