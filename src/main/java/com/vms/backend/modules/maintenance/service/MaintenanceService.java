package com.vms.backend.modules.maintenance.service;

import com.vms.backend.common.exception.BusinessException;
import com.vms.backend.common.response.PageResponse;
import com.vms.backend.modules.maintenance.dto.*;
import com.vms.backend.modules.maintenance.entity.MaintenanceRecord;
import com.vms.backend.modules.maintenance.entity.MaintenanceType;
import com.vms.backend.modules.maintenance.repository.MaintenanceRepository;
import com.vms.backend.modules.vehicles.entity.Vehicle;
import com.vms.backend.modules.vehicles.repository.VehicleRepository;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class MaintenanceService {

    private final MaintenanceRepository maintenanceRepository;
    private final VehicleRepository vehicleRepository;

    public MaintenanceService(
            MaintenanceRepository maintenanceRepository,
            VehicleRepository vehicleRepository
    ) {
        this.maintenanceRepository = maintenanceRepository;
        this.vehicleRepository = vehicleRepository;
    }

    public MaintenanceResponse create(Long vehicleId, MaintenanceRequest request) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .filter(v -> v.getArchivedAt() == null)
                .orElseThrow(() -> new BusinessException(
                        "Active vehicle not found."
                ));

        validateDates(request);

        MaintenanceRecord record = new MaintenanceRecord();
        record.setVehicle(vehicle);
        applyRequest(record, request);

        return toResponse(maintenanceRepository.save(record));
    }

    @Transactional(readOnly = true)
    public PageResponse<MaintenanceResponse> getVehicleHistory(
            Long vehicleId,
            MaintenanceType type,
            LocalDate from,
            LocalDate to,
            int page,
            int size
    ) {
        if (!vehicleRepository.existsById(vehicleId)) {
            throw new BusinessException("Vehicle not found.");
        }

        validatePeriod(from, to);
        Pageable pageable = createPageable(page, size);

        Specification<MaintenanceRecord> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("vehicle").get("id"), vehicleId));

            if (type != null) {
                predicates.add(cb.equal(root.get("maintenanceType"), type));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                        root.get("maintenanceDate"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(
                        root.get("maintenanceDate"), to));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<MaintenanceResponse> result = maintenanceRepository
                .findAll(specification, pageable)
                .map(this::toResponse);

        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public MaintenanceResponse getById(Long id) {
        return toResponse(findRecord(id));
    }

    public MaintenanceResponse update(Long id, MaintenanceRequest request) {
        MaintenanceRecord record = findRecord(id);

        if (record.getVehicle().getArchivedAt() != null) {
            throw new BusinessException(
                    "Cannot update maintenance for an archived vehicle."
            );
        }

        validateDates(request);
        applyRequest(record, request);

        return toResponse(maintenanceRepository.save(record));
    }

    public void delete(Long id) {
        MaintenanceRecord record = findRecord(id);

        if (record.getVehicle().getArchivedAt() != null) {
            throw new BusinessException(
                    "Cannot delete maintenance for an archived vehicle."
            );
        }

        maintenanceRepository.delete(record);
    }

    @Transactional(readOnly = true)
    public MaintenanceSummary getSummary(Long vehicleId) {
        if (vehicleId != null && !vehicleRepository.existsById(vehicleId)) {
            throw new BusinessException("Vehicle not found.");
        }

        long count = vehicleId == null
                ? maintenanceRepository.count()
                : maintenanceRepository.countByVehicleId(vehicleId);

        BigDecimal total = maintenanceRepository.calculateTotalCost(vehicleId);

        return new MaintenanceSummary(count, total);
    }

    private MaintenanceRecord findRecord(Long id) {
        return maintenanceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(
                        "Maintenance record not found."
                ));
    }

    private void applyRequest(
            MaintenanceRecord record,
            MaintenanceRequest request
    ) {
        record.setMaintenanceType(request.maintenanceType());
        record.setMaintenanceDate(request.maintenanceDate());
        record.setCost(request.cost());
        record.setWorkshop(request.workshop());
        record.setNotes(request.notes());
        record.setNextMaintenanceDate(request.nextMaintenanceDate());
    }

    private void validateDates(MaintenanceRequest request) {
        if (request.nextMaintenanceDate() != null
                && request.nextMaintenanceDate()
                .isBefore(request.maintenanceDate())) {
            throw new BusinessException(
                    "Next maintenance date cannot be before maintenance date."
            );
        }
    }

    private void validatePeriod(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessException(
                    "Start date cannot be after end date."
            );
        }
    }

    private Pageable createPageable(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BusinessException(
                    "Page must be non-negative and size must be between 1 and 100."
            );
        }

        return PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "maintenanceDate")
        );
    }

    private MaintenanceResponse toResponse(MaintenanceRecord record) {
        return new MaintenanceResponse(
                record.getId(),
                record.getVehicle().getId(),
                record.getVehicle().getVehicleNumber(),
                record.getMaintenanceType(),
                record.getMaintenanceDate(),
                record.getCost(),
                record.getWorkshop(),
                record.getNotes(),
                record.getNextMaintenanceDate(),
                record.getCreatedAt(),
                record.getUpdatedAt()
        );
    }
}