package com.vms.backend.modules.dashboard.service;

import com.vms.backend.modules.assignments.repository.AssignmentRepository;
import com.vms.backend.modules.dashboard.dto.DashboardResponse;
import com.vms.backend.modules.documents.repository.VehicleDocumentRepository;
import com.vms.backend.modules.drivers.repository.DriverRepository;
import com.vms.backend.modules.maintenance.repository.MaintenanceRepository;
import com.vms.backend.modules.vehicles.repository.VehicleRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private VehicleDocumentRepository documentRepository;

    @Mock
    private MaintenanceRepository maintenanceRepository;

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private AssignmentRepository assignmentRepository;

    @InjectMocks
    private DashboardService dashboardService;

    private void mockCommonStatistics() {
        when(vehicleRepository.countByArchivedAtIsNull()).thenReturn(20L);
        when(vehicleRepository.countByArchivedAtIsNullAndStatusIgnoreCase("Active"))
                .thenReturn(12L);
        when(vehicleRepository.countByArchivedAtIsNullAndStatusIgnoreCase("Inactive"))
                .thenReturn(5L);
        when(vehicleRepository.countByArchivedAtIsNullAndStatusIgnoreCase("Under Maintenance"))
                .thenReturn(3L);

        when(documentRepository.countForActiveVehicles()).thenReturn(40L);
        when(documentRepository.countExpiredForActiveVehicles(any())).thenReturn(5L);
        when(documentRepository.countExpiringSoonForActiveVehicles(any(), any()))
                .thenReturn(8L);
        when(documentRepository.countValidForActiveVehicles(any())).thenReturn(22L);
        when(documentRepository.countWithoutExpiryForActiveVehicles()).thenReturn(5L);

        when(maintenanceRepository.countAllMaintenanceRecords()).thenReturn(15L);
        when(maintenanceRepository.calculateOverallMaintenanceCost())
                .thenReturn(new BigDecimal("12500.00"));

        when(driverRepository.countByArchivedAtIsNull()).thenReturn(10L);
        when(driverRepository.countByArchivedAtIsNullAndStatusIgnoreCase("ACTIVE"))
                .thenReturn(8L);
        when(driverRepository.countByArchivedAtIsNullAndStatusIgnoreCase("INACTIVE"))
                .thenReturn(2L);

        when(assignmentRepository.countDistinctActiveAssignedDrivers()).thenReturn(6L);
        when(assignmentRepository.countByReleasedAtIsNull()).thenReturn(6L);
    }

    @Test
    void getDashboardShouldReturnVehicleStatistics() {
        mockCommonStatistics();

        DashboardResponse result = dashboardService.getDashboard();

        assertNotNull(result);
        assertEquals(20L, result.vehicles().total());
        assertEquals(12L, result.vehicles().active());
        assertEquals(5L, result.vehicles().inactive());
        assertEquals(3L, result.vehicles().underMaintenance());
    }

    @Test
    void getDashboardShouldReturnDocumentStatistics() {
        mockCommonStatistics();

        DashboardResponse result = dashboardService.getDashboard();

        assertEquals(40L, result.documents().total());
        assertEquals(5L, result.documents().expired());
        assertEquals(8L, result.documents().expiringSoon());
        assertEquals(22L, result.documents().valid());
        assertEquals(5L, result.documents().noExpiryDate());
    }

    @Test
    void getDashboardShouldReturnMaintenanceStatistics() {
        mockCommonStatistics();

        DashboardResponse result = dashboardService.getDashboard();

        assertEquals(15L, result.maintenance().totalRecords());
        assertEquals(
                new BigDecimal("12500.00"),
                result.maintenance().totalCost()
        );
    }

    @Test
    void getDashboardShouldReturnDriverStatistics() {
        mockCommonStatistics();

        DashboardResponse result = dashboardService.getDashboard();

        assertEquals(10L, result.drivers().total());
        assertEquals(8L, result.drivers().active());
        assertEquals(2L, result.drivers().inactive());
        assertEquals(6L, result.drivers().assigned());
    }

    @Test
    void getDashboardShouldReturnActiveAssignments() {
        mockCommonStatistics();

        DashboardResponse result = dashboardService.getDashboard();

        assertEquals(6L, result.activeAssignments());
    }

    @Test
    void getDashboardShouldUseZeroWhenMaintenanceCostIsNull() {
        mockCommonStatistics();

        when(maintenanceRepository.calculateOverallMaintenanceCost())
                .thenReturn(null);

        DashboardResponse result = dashboardService.getDashboard();

        assertEquals(
                BigDecimal.ZERO,
                result.maintenance().totalCost()
        );
    }
}