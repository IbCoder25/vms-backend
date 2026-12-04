package com.vms.backend.modules.maintenance.controller;

import com.vms.backend.common.response.ApiResponse;
import com.vms.backend.common.response.PageResponse;
import com.vms.backend.modules.maintenance.dto.*;
import com.vms.backend.modules.maintenance.entity.MaintenanceType;
import com.vms.backend.modules.maintenance.service.MaintenanceService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
public class MaintenanceController {

    private final MaintenanceService maintenanceService;

    public MaintenanceController(MaintenanceService maintenanceService) {
        this.maintenanceService = maintenanceService;
    }

    @PostMapping("/vehicles/{vehicleId}/maintenance")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<MaintenanceResponse> create(
            @PathVariable Long vehicleId,
            @Valid @RequestBody MaintenanceRequest request
    ) {
        return ApiResponse.success(
                "Maintenance record created successfully.",
                maintenanceService.create(vehicleId, request)
        );
    }

    @GetMapping("/vehicles/{vehicleId}/maintenance")
    public ApiResponse<PageResponse<MaintenanceResponse>> getVehicleHistory(
            @PathVariable Long vehicleId,
            @RequestParam(required = false) MaintenanceType type,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.success(
                "Maintenance history retrieved successfully.",
                maintenanceService.getVehicleHistory(
                        vehicleId, type, from, to, page, size
                )
        );
    }

    @GetMapping("/maintenance/{id}")
    public ApiResponse<MaintenanceResponse> getById(
            @PathVariable Long id
    ) {
        return ApiResponse.success(
                "Maintenance record retrieved successfully.",
                maintenanceService.getById(id)
        );
    }

    @PutMapping("/maintenance/{id}")
    public ApiResponse<MaintenanceResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody MaintenanceRequest request
    ) {
        return ApiResponse.success(
                "Maintenance record updated successfully.",
                maintenanceService.update(id, request)
        );
    }

    @DeleteMapping("/maintenance/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        maintenanceService.delete(id);
        return ApiResponse.success(
                "Maintenance record deleted successfully.",
                null
        );
    }

    @GetMapping("/maintenance/summary")
    public ApiResponse<MaintenanceSummary> getSummary(
            @RequestParam(required = false) Long vehicleId
    ) {
        return ApiResponse.success(
                "Maintenance summary retrieved successfully.",
                maintenanceService.getSummary(vehicleId)
        );
    }
}