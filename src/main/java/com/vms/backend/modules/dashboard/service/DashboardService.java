package com.vms.backend.modules.dashboard.service;

import com.vms.backend.modules.assignments.repository.AssignmentRepository;
import com.vms.backend.modules.dashboard.dto.DashboardResponse;
import com.vms.backend.modules.dashboard.dto.DocumentStatistics;
import com.vms.backend.modules.dashboard.dto.DriverStatistics;
import com.vms.backend.modules.dashboard.dto.MaintenanceStatistics;
import com.vms.backend.modules.dashboard.dto.VehicleStatistics;
import com.vms.backend.modules.documents.repository.VehicleDocumentRepository;
import com.vms.backend.modules.drivers.repository.DriverRepository;
import com.vms.backend.modules.maintenance.repository.MaintenanceRepository;
import com.vms.backend.modules.vehicles.repository.VehicleRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Service
public class DashboardService {

    private static final int EXPIRY_WARNING_DAYS = 30;

    private final VehicleRepository vehicleRepository;
    private final VehicleDocumentRepository documentRepository;
    private final MaintenanceRepository maintenanceRepository;
    private final DriverRepository driverRepository;
    private final AssignmentRepository assignmentRepository;

    public DashboardService(
            VehicleRepository vehicleRepository,
            VehicleDocumentRepository documentRepository,
            MaintenanceRepository maintenanceRepository,
            DriverRepository driverRepository,
            AssignmentRepository assignmentRepository) {

        this.vehicleRepository = vehicleRepository;
        this.documentRepository = documentRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.driverRepository = driverRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {

        LocalDate today = LocalDate.now();
        LocalDate expiryWarningDate = today.plusDays(EXPIRY_WARNING_DAYS);

        // 1. Vehicle statistics: archived vehicles are excluded.
        VehicleStatistics vehicleStatistics = new VehicleStatistics(
                vehicleRepository.countByArchivedAtIsNull(),
                vehicleRepository.countByArchivedAtIsNullAndStatusIgnoreCase("Active"),
                vehicleRepository.countByArchivedAtIsNullAndStatusIgnoreCase("Inactive"),
                vehicleRepository.countByArchivedAtIsNullAndStatusIgnoreCase("Under Maintenance")
        );

        // 2. Document statistics: only documents of non-archived vehicles.
        DocumentStatistics documentStatistics = new DocumentStatistics(
                documentRepository.countForActiveVehicles(),
                documentRepository.countExpiredForActiveVehicles(today),
                documentRepository.countExpiringSoonForActiveVehicles(
                        today, expiryWarningDate),
                documentRepository.countValidForActiveVehicles(expiryWarningDate),
                documentRepository.countWithoutExpiryForActiveVehicles()
        );

        // 3. Maintenance statistics: preserve the complete financial history.
        BigDecimal totalMaintenanceCost =
                maintenanceRepository.calculateOverallMaintenanceCost();

        if (totalMaintenanceCost == null) {
            totalMaintenanceCost = BigDecimal.ZERO;
        }

        MaintenanceStatistics maintenanceStatistics = new MaintenanceStatistics(
                maintenanceRepository.countAllMaintenanceRecords(),
                totalMaintenanceCost
        );

        // 4. Driver statistics: archived drivers are excluded.
        DriverStatistics driverStatistics = new DriverStatistics(
                driverRepository.countByArchivedAtIsNull(),
                driverRepository.countByArchivedAtIsNullAndStatusIgnoreCase("ACTIVE"),
                driverRepository.countByArchivedAtIsNullAndStatusIgnoreCase("INACTIVE"),
                assignmentRepository.countDistinctActiveAssignedDrivers()
        );

        // 5. Total active driver-vehicle assignments.
        long activeAssignments = assignmentRepository.countByReleasedAtIsNull();

        return new DashboardResponse(
                Instant.now(),
                vehicleStatistics,
                documentStatistics,
                maintenanceStatistics,
                driverStatistics,
                activeAssignments
        );
    }
}