package com.garage.catalogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class KnownIssueRepositoryTest {

    @Autowired
    private KnownIssueRepository repository;

    @Test
    void loadsSeededKnownIssuesFromDatabase() {
        List<KnownIssue> csuaIssues = repository.findByProfileKey("CSUA");

        assertTrue(csuaIssues.size() >= 3);
    }

    @Test
    void findsIssuesAcrossEngineAndGearboxProfiles() {
        List<KnownIssue> combined = repository.findByProfileKeyIn(List.of("CSUA", "PNE"));

        assertTrue(combined.stream().anyMatch(i -> i.getComponentCode().equals("WATER_PUMP")));
        assertTrue(combined.stream().anyMatch(i -> i.getComponentCode().equals("DMF_CLUTCH")));
    }

    @Test
    void rejectsNegativeStartMileage() {
        assertThrows(IllegalArgumentException.class, () ->
                new KnownIssue("TEST", "X", "Bad", "Desc", -100, 50000,
                        Severity.RELIABILITY, "Sample", Confidence.LOW));
    }

    @Test
    void rejectsEndMileageLowerThanStartMileage() {
        assertThrows(IllegalArgumentException.class, () ->
                new KnownIssue("TEST", "X", "Bad", "Desc", 100000, 80000,
                        Severity.RELIABILITY, "Sample", Confidence.LOW));
    }

    @Test
    void savesNewProfileWithoutCodeChanges() {
        repository.save(new KnownIssue("K20A", "VTC_ACTUATOR", "Cold-start VTC rattle",
                "Brief rattle on cold start from worn VTC gear.", 120000, 200000,
                Severity.RELIABILITY, "Honda specialist reports", Confidence.HIGH));

        List<KnownIssue> found = repository.findByProfileKey("K20A");
        assertEquals(1, found.size());
        assertEquals("VTC_ACTUATOR", found.get(0).getComponentCode());
    }
}
