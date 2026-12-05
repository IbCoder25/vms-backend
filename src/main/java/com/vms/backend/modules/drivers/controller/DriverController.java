package com.vms.backend.modules.drivers.controller;

import com.vms.backend.common.response.ApiResponse;
import com.vms.backend.modules.assignments.dto.AssignmentResponse;
import com.vms.backend.modules.assignments.service.AssignmentService;
import com.vms.backend.modules.drivers.dto.DriverRequest;
import com.vms.backend.modules.drivers.dto.DriverResponse;
import com.vms.backend.modules.drivers.service.DriverService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/drivers")
public class DriverController {

    private final DriverService driverService;
    private final AssignmentService assignmentService;

    public DriverController(
            DriverService driverService,
            AssignmentService assignmentService) {
        this.driverService = driverService;
        this.assignmentService = assignmentService;
    }

    // GET: Retrieve all active drivers.
    @GetMapping
    public ApiResponse<List<DriverResponse>> getAllDrivers() {
        return ApiResponse.success(
                "Drivers retrieved successfully.",
                driverService.getAllDrivers());
    }

    // GET: Retrieve archived drivers.
    @GetMapping("/archived")
    public ApiResponse<List<DriverResponse>> getArchivedDrivers() {
        return ApiResponse.success(
                "Archived drivers retrieved successfully.",
                driverService.getArchivedDrivers());
    }

    // GET: Retrieve one active driver.
    @GetMapping("/{id}")
    public ApiResponse<DriverResponse> getDriverById(
            @PathVariable Long id) {
        return ApiResponse.success(
                "Driver retrieved successfully.",
                driverService.getDriverById(id));
    }

    // GET: Retrieve a driver's assignment history.
    @GetMapping("/{id}/assignments")
    public ApiResponse<List<AssignmentResponse>> getDriverAssignmentHistory(
            @PathVariable Long id) {
        return ApiResponse.success(
                "Driver assignment history retrieved successfully.",
                assignmentService.getDriverAssignmentHistory(id));
    }

    // POST: Register a new driver.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DriverResponse> createDriver(
            @Valid @RequestBody DriverRequest request) {
        return ApiResponse.success(
                "Driver registered successfully.",
                driverService.createDriver(request));
    }

    // PUT: Update an existing driver.
    @PutMapping("/{id}")
    public ApiResponse<DriverResponse> updateDriver(
            @PathVariable Long id,
            @Valid @RequestBody DriverRequest request) {
        return ApiResponse.success(
                "Driver updated successfully.",
                driverService.updateDriver(id, request));
    }

    // POST: Restore an archived driver.
    @PostMapping("/{id}/restore")
    public ApiResponse<DriverResponse> restoreDriver(
            @PathVariable Long id) {
        return ApiResponse.success(
                "Driver restored successfully.",
                driverService.restoreDriver(id));
    }

    // DELETE: Archive a driver.
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteDriver(
            @PathVariable Long id) {
        driverService.deleteDriver(id);
        return ApiResponse.success(
                "Driver archived successfully.",
                null);
    }
}