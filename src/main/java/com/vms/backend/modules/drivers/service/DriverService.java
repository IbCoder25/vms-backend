package com.vms.backend.modules.drivers.service;

import com.vms.backend.common.exception.BusinessException;
import com.vms.backend.common.exception.ResourceNotFoundException;
import com.vms.backend.modules.assignments.repository.AssignmentRepository;
import com.vms.backend.modules.drivers.dto.DriverRequest;
import com.vms.backend.modules.drivers.dto.DriverResponse;
import com.vms.backend.modules.drivers.entity.Driver;
import com.vms.backend.modules.drivers.repository.DriverRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class DriverService {

    private final DriverRepository driverRepository;
    private final AssignmentRepository assignmentRepository;

    public DriverService(
            DriverRepository driverRepository,
            AssignmentRepository assignmentRepository) {

        this.driverRepository = driverRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional(readOnly = true)
    public List<DriverResponse> getAllDrivers() {
        return driverRepository.findAllByArchivedAtIsNull()
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<DriverResponse> getArchivedDrivers() {
        return driverRepository.findAllByArchivedAtIsNotNull()
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DriverResponse getDriverById(Long id) {
        return toResponse(findActiveDriver(id));
    }

    public DriverResponse createDriver(DriverRequest request) {
        String license = normalizeLicense(request.getLicenseNumber());

        if (driverRepository.existsByLicenseNumberIgnoreCase(license)) {
            throw new BusinessException("Driver license number already exists.");
        }

        Driver driver = new Driver();
        applyRequest(driver, request);
        driver.setLicenseNumber(license);

        return toResponse(driverRepository.save(driver));
    }

    public DriverResponse updateDriver(Long id, DriverRequest request) {
        Driver driver = findActiveDriver(id);
        String license = normalizeLicense(request.getLicenseNumber());

        if (driverRepository.existsByLicenseNumberIgnoreCaseAndIdNot(
                license, id)) {
            throw new BusinessException("Driver license number already exists.");
        }

        if ("INACTIVE".equalsIgnoreCase(request.getStatus())
                && assignmentRepository.existsByDriverIdAndReleasedAtIsNull(id)) {
            throw new BusinessException(
                    "Release the driver's active vehicle assignment before setting the driver to INACTIVE."
            );
        }

        applyRequest(driver, request);
        driver.setLicenseNumber(license);

        return toResponse(driverRepository.save(driver));
    }

    public void deleteDriver(Long id) {
        Driver driver = findActiveDriver(id);

        if (assignmentRepository.existsByDriverIdAndReleasedAtIsNull(id)) {
            throw new BusinessException(
                    "Release the driver's active vehicle assignment before archiving this driver."
            );
        }

        driver.setArchivedAt(Instant.now());
        driverRepository.save(driver);
    }

    public DriverResponse restoreDriver(Long id) {
        Driver driver = driverRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Driver not found with ID: " + id));

        if (driver.getArchivedAt() == null) {
            throw new BusinessException("Driver is not archived.");
        }

        driver.setArchivedAt(null);
        return toResponse(driverRepository.save(driver));
    }

    private Driver findActiveDriver(Long id) {
        return driverRepository.findByIdAndArchivedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Active driver not found with ID: " + id));
    }

    private String normalizeLicense(String license) {
        if (license == null || license.isBlank()) {
            throw new BusinessException("Driver license number is required.");
        }
        return license.trim().toUpperCase(Locale.ROOT);
    }

    private void applyRequest(Driver driver, DriverRequest request) {
        driver.setFullName(request.getFullName().trim());
        driver.setPhoneNumber(request.getPhoneNumber().trim());

        driver.setEmail(request.getEmail() == null || request.getEmail().isBlank()
                ? null : request.getEmail().trim());

        driver.setAddress(request.getAddress() == null || request.getAddress().isBlank()
                ? null : request.getAddress().trim());

        String status = request.getStatus();
        driver.setStatus(status == null || status.isBlank()
                ? "ACTIVE" : status.trim().toUpperCase(Locale.ROOT));
    }

    private DriverResponse toResponse(Driver driver) {
        return new DriverResponse(
                driver.getId(),
                driver.getFullName(),
                driver.getLicenseNumber(),
                driver.getPhoneNumber(),
                driver.getEmail(),
                driver.getAddress(),
                driver.getStatus(),
                driver.getCreatedAt(),
                driver.getUpdatedAt());
    }
}