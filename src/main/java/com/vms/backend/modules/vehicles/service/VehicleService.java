package com.vms.backend.modules.vehicles.service;

import com.vms.backend.common.exception.BusinessException;
import com.vms.backend.common.exception.ResourceNotFoundException;
import com.vms.backend.common.response.PageResponse;
import com.vms.backend.modules.assignments.repository.AssignmentRepository;
import com.vms.backend.modules.vehicles.dto.VehicleRequest;
import com.vms.backend.modules.vehicles.dto.VehicleResponse;
import com.vms.backend.modules.vehicles.entity.Vehicle;
import com.vms.backend.modules.vehicles.repository.VehicleRepository;
import com.vms.backend.modules.vehicles.specification.VehicleSpecification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final AssignmentRepository assignmentRepository;

    private static final int MAX_SIZE = 100;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "vehicleNumber", "company",
            "type", "brand", "model", "status");

    public VehicleService(
            VehicleRepository vehicleRepository,
            AssignmentRepository assignmentRepository) {
        this.vehicleRepository = vehicleRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> getAllVehicles() {
        return vehicleRepository.findAll(
                VehicleSpecification.filter(null, null, null, null, false))
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<VehicleResponse> searchVehicles(
            String search,
            String status,
            String company,
            String type,
            int page,
            int size,
            String sortBy,
            String direction) {

        Pageable pageable = createPageable(page, size, sortBy, direction);

        Page<VehicleResponse> result = vehicleRepository.findAll(
                VehicleSpecification.filter(
                        search, status, company, type, false),
                pageable).map(this::toResponse);

        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public PageResponse<VehicleResponse> getArchivedVehicles(
            int page,
            int size,
            String sortBy,
            String direction) {

        Pageable pageable = createPageable(page, size, sortBy, direction);

        Page<VehicleResponse> result = vehicleRepository.findAll(
                VehicleSpecification.filter(
                        null, null, null, null, true),
                pageable).map(this::toResponse);

        return PageResponse.from(result);
    }

    public VehicleResponse createVehicle(VehicleRequest request) {
        String vehicleNumber = request.getVehicleNumber().trim();

        if (vehicleRepository.existsByVehicleNumberIgnoreCase(vehicleNumber)) {
            throw new BusinessException("Vehicle number already exists.");
        }

        Vehicle vehicle = toEntity(request);
        vehicle.setVehicleNumber(vehicleNumber);

        return toResponse(vehicleRepository.save(vehicle));
    }

    public VehicleResponse updateVehicle(Long id, VehicleRequest request) {
        Vehicle existingVehicle = findActiveVehicle(id);

        String newVehicleNumber = request.getVehicleNumber().trim();

        boolean numberUsedByAnotherVehicle =
                vehicleRepository.existsByVehicleNumberIgnoreCase(newVehicleNumber);

        if (numberUsedByAnotherVehicle
                && !existingVehicle.getVehicleNumber()
                        .equalsIgnoreCase(newVehicleNumber)) {
            throw new BusinessException("Vehicle number already exists.");
        }

        if (assignmentRepository.existsByVehicleIdAndReleasedAtIsNull(id)) {
            String requestedStatus = request.getStatus() == null
                    ? ""
                    : request.getStatus().trim().toUpperCase(Locale.ROOT);

            if (!"ACTIVE".equals(requestedStatus)) {
                throw new BusinessException(
                        "Release the vehicle's active driver assignment before changing its status."
                );
            }
        }

        existingVehicle.setVehicleNumber(newVehicleNumber);
        existingVehicle.setCompany(request.getCompany());
        existingVehicle.setType(request.getType());
        existingVehicle.setBrand(request.getBrand());
        existingVehicle.setModel(request.getModel());
        existingVehicle.setStatus(request.getStatus());

        return toResponse(vehicleRepository.save(existingVehicle));
    }

    public void deleteVehicle(Long id) {
        Vehicle vehicle = findActiveVehicle(id);

        if (assignmentRepository.existsByVehicleIdAndReleasedAtIsNull(id)) {
            throw new BusinessException(
                    "Release the vehicle's active driver assignment before archiving this vehicle."
            );
        }

        vehicle.setArchivedAt(Instant.now());
        vehicleRepository.save(vehicle);
    }

    public VehicleResponse restoreVehicle(Long id) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Vehicle not found with ID: " + id));

        if (vehicle.getArchivedAt() == null) {
            throw new BusinessException("Vehicle is not archived.");
        }

        vehicle.setArchivedAt(null);
        return toResponse(vehicleRepository.save(vehicle));
    }

    private Vehicle findActiveVehicle(Long id) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Vehicle not found with ID: " + id));

        if (vehicle.getArchivedAt() != null) {
            throw new ResourceNotFoundException(
                    "Active vehicle not found with ID: " + id);
        }

        return vehicle;
    }

    private Pageable createPageable(
            int page,
            int size,
            String sortBy,
            String direction) {

        if (page < 0) {
            throw new BusinessException("Page number cannot be negative.");
        }

        if (size < 1 || size > MAX_SIZE) {
            throw new BusinessException(
                    "Page size must be between 1 and " + MAX_SIZE + ".");
        }

        String field = (sortBy == null || sortBy.isBlank())
                ? "id"
                : sortBy.trim();

        if (!ALLOWED_SORT_FIELDS.contains(field)) {
            throw new BusinessException("Invalid sorting field: " + field);
        }

        Sort.Direction sortDirection;

        try {
            sortDirection = Sort.Direction.fromString(
                    direction == null || direction.isBlank()
                            ? "asc"
                            : direction);
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(
                    "Sort direction must be 'asc' or 'desc'.");
        }

        return PageRequest.of(page, size, Sort.by(sortDirection, field));
    }

    private Vehicle toEntity(VehicleRequest request) {
        Vehicle vehicle = new Vehicle();

        vehicle.setVehicleNumber(request.getVehicleNumber());
        vehicle.setCompany(request.getCompany());
        vehicle.setType(request.getType());
        vehicle.setBrand(request.getBrand());
        vehicle.setModel(request.getModel());
        vehicle.setStatus(request.getStatus());

        return vehicle;
    }

    private VehicleResponse toResponse(Vehicle vehicle) {
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getVehicleNumber(),
                vehicle.getCompany(),
                vehicle.getType(),
                vehicle.getBrand(),
                vehicle.getModel(),
                vehicle.getStatus());
    }
}