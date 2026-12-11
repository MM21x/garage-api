package com.garage.vehicle;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse create(@Valid @RequestBody CreateVehicleRequest request) {
        return VehicleResponse.from(vehicleService.createVehicle(request));
    }

    @GetMapping
    public List<VehicleResponse> list() {
        return vehicleService.listVehicles().stream()
                .map(VehicleResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public VehicleResponse get(@PathVariable Long id) {
        return VehicleResponse.from(vehicleService.getVehicle(id));
    }

    @PatchMapping("/{id}/mileage")
    public VehicleResponse updateMileage(@PathVariable Long id,
                                         @Valid @RequestBody UpdateMileageRequest request) {
        return VehicleResponse.from(vehicleService.updateMileage(id, request.currentMileageKm()));
    }
}
