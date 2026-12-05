package com.vms.backend.modules.vehicles.controller;

import com.vms.backend.common.response.ApiResponse;
import com.vms.backend.common.response.PageResponse;
import com.vms.backend.modules.assignments.dto.AssignmentResponse;
import com.vms.backend.modules.assignments.service.AssignmentService;
import com.vms.backend.modules.vehicles.dto.VehicleRequest;
import com.vms.backend.modules.vehicles.dto.VehicleResponse;
import com.vms.backend.modules.vehicles.service.VehicleService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/vehicles")
public class VehicleController {

    private final VehicleService vehicleService;
    private final AssignmentService assignmentService;

    public VehicleController(
            VehicleService vehicleService,
            AssignmentService assignmentService) {
        this.vehicleService = vehicleService;
        this.assignmentService = assignmentService;
    }

    @GetMapping
    public ApiResponse<List<VehicleResponse>> getAllVehicles() {
        List<VehicleResponse> vehicles = vehicleService.getAllVehicles();

        return ApiResponse.success(
                "Vehicles retrieved successfully.", vehicles);
    }

    @GetMapping("/search")
    public ApiResponse<PageResponse<VehicleResponse>> searchVehicles(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String company,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {

        PageResponse<VehicleResponse> result = vehicleService.searchVehicles(
                search, status, company, type,
                page, size, sortBy, direction);

        return ApiResponse.success(
                "Vehicles search completed successfully.", result);
    }

    @GetMapping("/archived")
    public ApiResponse<PageResponse<VehicleResponse>> getArchivedVehicles(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {

        PageResponse<VehicleResponse> result = vehicleService.getArchivedVehicles(
                page, size, sortBy, direction);

        return ApiResponse.success(
                "Archived vehicles retrieved successfully.", result);
    }

    // Retrieve a vehicle's complete assignment history.
    @GetMapping("/{id}/assignments")
    public ApiResponse<List<AssignmentResponse>> getVehicleAssignmentHistory(
            @PathVariable Long id) {
        return ApiResponse.success(
                "Vehicle assignment history retrieved successfully.",
                assignmentService.getVehicleAssignmentHistory(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<VehicleResponse> createVehicle(
            @Valid @RequestBody VehicleRequest request) {
        VehicleResponse vehicle = vehicleService.createVehicle(request);

        return ApiResponse.success(
                "Vehicle registered successfully.", vehicle);
    }

    @PutMapping("/{id}")
    public ApiResponse<VehicleResponse> updateVehicle(
            @PathVariable Long id,
            @Valid @RequestBody VehicleRequest request) {
        VehicleResponse vehicle = vehicleService.updateVehicle(id, request);

        return ApiResponse.success(
                "Vehicle updated successfully.", vehicle);
    }

    @PostMapping("/{id}/restore")
    public ApiResponse<VehicleResponse> restoreVehicle(
            @PathVariable Long id) {
        VehicleResponse vehicle = vehicleService.restoreVehicle(id);

        return ApiResponse.success(
                "Vehicle restored successfully.", vehicle);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteVehicle(
            @PathVariable Long id) {
        vehicleService.deleteVehicle(id);

        return ApiResponse.success(
                "Vehicle archived successfully.", null);
    }
}