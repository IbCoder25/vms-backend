package com.vms.backend.modules.maintenance.service;

import com.vms.backend.common.exception.BusinessException;
import com.vms.backend.modules.maintenance.dto.MaintenanceRequest;
import com.vms.backend.modules.maintenance.entity.MaintenanceRecord;
import com.vms.backend.modules.maintenance.entity.MaintenanceType;
import com.vms.backend.modules.maintenance.repository.MaintenanceRepository;
import com.vms.backend.modules.vehicles.entity.Vehicle;
import com.vms.backend.modules.vehicles.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MaintenanceServiceTest {

    @Mock
    private MaintenanceRepository maintenanceRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @InjectMocks
    private MaintenanceService maintenanceService;

    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        vehicle = new Vehicle();
        vehicle.setVehicleNumber("TEST-123");
        vehicle.setArchivedAt(null);

        org.mockito.Mockito.lenient().when(vehicleRepository.findById(1L))
                .thenReturn(Optional.of(vehicle));
    }

    private MaintenanceRequest validRequest() {
        return new MaintenanceRequest(
                MaintenanceType.OIL_CHANGE,
                LocalDate.now(),
                new BigDecimal("1500.00"),
                "Test Workshop",
                "Regular oil change",
                LocalDate.now().plusMonths(3)
        );
    }

    @Test
    void createMaintenanceSuccessfully() {
        when(maintenanceRepository.save(any(MaintenanceRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = maintenanceService.create(1L, validRequest());

        assertNotNull(result);
        assertEquals("TEST-123", result.vehicleNumber());
        assertEquals(MaintenanceType.OIL_CHANGE, result.maintenanceType());
        assertEquals(new BigDecimal("1500.00"), result.cost());

        verify(maintenanceRepository).save(any(MaintenanceRecord.class));
    }

    @Test
    void rejectMaintenanceForArchivedVehicle() {
        vehicle.setArchivedAt(Instant.now());

        assertThrows(
                BusinessException.class,
                () -> maintenanceService.create(1L, validRequest())
        );

        verify(maintenanceRepository, never()).save(any());
    }

    @Test
    void rejectMaintenanceForUnknownVehicle() {
        when(vehicleRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> maintenanceService.create(99L, validRequest())
        );

        verify(maintenanceRepository, never()).save(any());
    }

    @Test
    void rejectNextMaintenanceDateBeforeMaintenanceDate() {
        MaintenanceRequest invalidRequest = new MaintenanceRequest(
                MaintenanceType.REPAIR,
                LocalDate.now(),
                new BigDecimal("500.00"),
                "Workshop",
                "Repair",
                LocalDate.now().minusDays(1)
        );

        assertThrows(
                BusinessException.class,
                () -> maintenanceService.create(1L, invalidRequest)
        );

        verify(maintenanceRepository, never()).save(any());
    }
}