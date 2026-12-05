package com.vms.backend.modules.assignments.service;

import com.vms.backend.common.exception.BusinessException;
import com.vms.backend.common.exception.ResourceNotFoundException;
import com.vms.backend.modules.assignments.dto.AssignmentRequest;
import com.vms.backend.modules.assignments.dto.AssignmentResponse;
import com.vms.backend.modules.assignments.entity.DriverVehicleAssignment;
import com.vms.backend.modules.assignments.repository.AssignmentRepository;
import com.vms.backend.modules.drivers.entity.Driver;
import com.vms.backend.modules.drivers.repository.DriverRepository;
import com.vms.backend.modules.vehicles.entity.Vehicle;
import com.vms.backend.modules.vehicles.repository.VehicleRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final DriverRepository driverRepository;
    private final VehicleRepository vehicleRepository;

    public AssignmentService(
            AssignmentRepository assignmentRepository,
            DriverRepository driverRepository,
            VehicleRepository vehicleRepository) {

        this.assignmentRepository = assignmentRepository;
        this.driverRepository = driverRepository;
        this.vehicleRepository = vehicleRepository;
    }

    // Create a new driver-vehicle assignment
    public AssignmentResponse createAssignment(AssignmentRequest request) {

        Driver driver = driverRepository
                .findByIdAndArchivedAtIsNull(request.getDriverId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Driver", "id", request.getDriverId()
                ));

        if (!"ACTIVE".equalsIgnoreCase(driver.getStatus())) {
            throw new BusinessException(
                    "Only active drivers can be assigned."
            );
        }

        Vehicle vehicle = vehicleRepository
                .findById(request.getVehicleId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Vehicle", "id", request.getVehicleId()
                ));

        if (vehicle.getArchivedAt() != null) {
            throw new BusinessException(
                    "Archived vehicles cannot be assigned."
            );
        }

        if (!"Active".equalsIgnoreCase(vehicle.getStatus())) {
            throw new BusinessException(
                    "Only active vehicles can be assigned."
            );
        }

        if (assignmentRepository
                .existsByDriverIdAndReleasedAtIsNull(driver.getId())) {
            throw new BusinessException(
                    "This driver already has an active vehicle assignment."
            );
        }

        if (assignmentRepository
                .existsByVehicleIdAndReleasedAtIsNull(vehicle.getId())) {
            throw new BusinessException(
                    "This vehicle is already assigned to another driver."
            );
        }

        DriverVehicleAssignment assignment =
                new DriverVehicleAssignment();

        assignment.setDriver(driver);
        assignment.setVehicle(vehicle);
        assignment.setNotes(request.getNotes());

        try {
            DriverVehicleAssignment saved =
                    assignmentRepository.saveAndFlush(assignment);

            return toResponse(saved);

        } catch (DataIntegrityViolationException exception) {
            throw new BusinessException(
                    "The driver or vehicle has already been assigned.",
                    exception
            );
        }
    }

    // Get all active assignments
    @Transactional(readOnly = true)
    public List<AssignmentResponse> getActiveAssignments() {

        return assignmentRepository.findAllByReleasedAtIsNull()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get complete assignment history
    @Transactional(readOnly = true)
    public List<AssignmentResponse> getAllAssignments() {

        return assignmentRepository
                .findAllByOrderByAssignedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get assignment by ID
    @Transactional(readOnly = true)
    public AssignmentResponse getAssignmentById(Long id) {

        DriverVehicleAssignment assignment =
                assignmentRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Assignment", "id", id
                                ));

        return toResponse(assignment);
    }

    // Get assignment history for a driver
    @Transactional(readOnly = true)
    public List<AssignmentResponse> getDriverAssignmentHistory(
            Long driverId) {

        if (!driverRepository.existsById(driverId)) {
            throw new ResourceNotFoundException(
                    "Driver", "id", driverId
            );
        }

        return assignmentRepository
                .findAllByDriverIdOrderByAssignedAtDesc(driverId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get assignment history for a vehicle
    @Transactional(readOnly = true)
    public List<AssignmentResponse> getVehicleAssignmentHistory(
            Long vehicleId) {

        if (!vehicleRepository.existsById(vehicleId)) {
            throw new ResourceNotFoundException(
                    "Vehicle", "id", vehicleId
            );
        }

        return assignmentRepository
                .findAllByVehicleIdOrderByAssignedAtDesc(vehicleId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Release an active assignment
    public AssignmentResponse releaseAssignment(Long assignmentId) {

        DriverVehicleAssignment assignment =
                assignmentRepository
                        .findByIdAndReleasedAtIsNull(assignmentId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Active assignment", "id", assignmentId
                        ));

        assignment.setReleasedAt(Instant.now());

        return toResponse(assignmentRepository.save(assignment));
    }

    // Convert Entity to Response DTO
    private AssignmentResponse toResponse(
            DriverVehicleAssignment assignment) {

        Driver driver = assignment.getDriver();
        Vehicle vehicle = assignment.getVehicle();

        return new AssignmentResponse(
                assignment.getId(),
                driver.getId(),
                driver.getFullName(),
                driver.getLicenseNumber(),
                vehicle.getId(),
                vehicle.getVehicleNumber(),
                assignment.getAssignedAt(),
                assignment.getReleasedAt(),
                assignment.getNotes()
        );
    }
}