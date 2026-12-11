package com.garage.history;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/vehicles/{vehicleId}/service-records")
public class ServiceRecordController {

    private final ServiceRecordService serviceRecordService;

    public ServiceRecordController(ServiceRecordService serviceRecordService) {
        this.serviceRecordService = serviceRecordService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceRecordResponse add(@PathVariable Long vehicleId,
                                     @Valid @RequestBody CreateServiceRecordRequest request) {
        return ServiceRecordResponse.from(serviceRecordService.addRecord(vehicleId, request), vehicleId);
    }

    @GetMapping
    public List<ServiceRecordResponse> list(@PathVariable Long vehicleId) {
        return serviceRecordService.listRecords(vehicleId).stream()
                .map(record -> ServiceRecordResponse.from(record, vehicleId))
                .toList();
    }
}
