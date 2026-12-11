package com.garage.catalogue;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class KnownIssue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // matches Vehicle.engineCode or gearboxCode, e.g. CSUA, PNE, N47
    @Column(nullable = false)
    private String profileKey;

    // matches ServiceRecord.componentCode when a fix can be logged, e.g. WATER_PUMP
    @Column(nullable = false)
    private String componentCode;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 1000)
    private String description;

    // mileage window where the problem is commonly reported (typicalToKm can be null for open-ended)
    @Column(nullable = false)
    private int typicalFromKm;

    private Integer typicalToKm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    // where the report came from, e.g. specialist guidance or owner clubs
    @Column(nullable = false)
    private String source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Confidence confidence;

    protected KnownIssue() {
    }

    public KnownIssue(String profileKey, String componentCode, String title, String description,
                      int typicalFromKm, Integer typicalToKm, Severity severity,
                      String source, Confidence confidence) {
        if (typicalFromKm < 0) {
            throw new IllegalArgumentException("typicalFromKm must be zero or positive");
        }
        if (typicalToKm != null && typicalToKm < typicalFromKm) {
            throw new IllegalArgumentException("typicalToKm cannot be less than typicalFromKm");
        }
        this.profileKey = profileKey;
        this.componentCode = componentCode;
        this.title = title;
        this.description = description;
        this.typicalFromKm = typicalFromKm;
        this.typicalToKm = typicalToKm;
        this.severity = severity;
        this.source = source;
        this.confidence = confidence;
    }

    public Long getId() { return id; }
    public String getProfileKey() { return profileKey; }
    public String getComponentCode() { return componentCode; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public int getTypicalFromKm() { return typicalFromKm; }
    public Integer getTypicalToKm() { return typicalToKm; }
    public Severity getSeverity() { return severity; }
    public String getSource() { return source; }
    public Confidence getConfidence() { return confidence; }
}
