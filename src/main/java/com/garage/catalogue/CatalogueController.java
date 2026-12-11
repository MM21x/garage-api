package com.garage.catalogue;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/catalogue")
public class CatalogueController {

    private final CatalogueService catalogueService;

    public CatalogueController(CatalogueService catalogueService) {
        this.catalogueService = catalogueService;
    }

    @GetMapping("/intervals")
    public List<ServiceInterval> listIntervals(@RequestParam(required = false) String profileKey) {
        return catalogueService.listIntervals(profileKey);
    }

    @PostMapping("/intervals")
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceInterval addInterval(@Valid @RequestBody CreateServiceIntervalRequest request) {
        return catalogueService.addInterval(request);
    }

    @GetMapping("/issues")
    public List<KnownIssue> listKnownIssues(@RequestParam(required = false) String profileKey) {
        return catalogueService.listKnownIssues(profileKey);
    }

    @PostMapping("/issues")
    @ResponseStatus(HttpStatus.CREATED)
    public KnownIssue addKnownIssue(@Valid @RequestBody CreateKnownIssueRequest request) {
        return catalogueService.addKnownIssue(request);
    }
}
