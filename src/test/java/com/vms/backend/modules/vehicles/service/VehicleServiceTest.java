package com.vms.backend.modules.vehicles.service;

import com.vms.backend.common.exception.BusinessException;
import com.vms.backend.modules.assignments.repository.AssignmentRepository;
import com.vms.backend.modules.vehicles.dto.VehicleRequest;
import com.vms.backend.modules.vehicles.dto.VehicleResponse;
import com.vms.backend.modules.vehicles.entity.Vehicle;
import com.vms.backend.modules.vehicles.repository.VehicleRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentMatchers;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private AssignmentRepository assignmentRepository;

    @InjectMocks
    private VehicleService vehicleService;

    private Vehicle createVehicle() {
        Vehicle vehicle = new Vehicle();
        vehicle.setVehicleNumber("DHAKA-TEST-001");
        vehicle.setCompany("Stark Group");
        vehicle.setType("Truck");
        vehicle.setBrand("Toyota");
        vehicle.setModel("Hilux");
        vehicle.setStatus("Active");
        return vehicle;
    }

    @Test
    void getAllVehiclesShouldReturnActiveVehicles() {
        Vehicle vehicle = createVehicle();

        when(vehicleRepository.findAll(
                ArgumentMatchers.<Specification<Vehicle>>any()
        )).thenReturn(List.of(vehicle));

        List<VehicleResponse> result = vehicleService.getAllVehicles();

        assertEquals(1, result.size());
        assertEquals("DHAKA-TEST-001", result.get(0).getVehicleNumber());

        verify(vehicleRepository).findAll(
                ArgumentMatchers.<Specification<Vehicle>>any()
        );
    }

    @Test
    void searchVehiclesShouldReturnPaginatedResults() {
        Vehicle vehicle = createVehicle();

        when(vehicleRepository.findAll(
                ArgumentMatchers.<Specification<Vehicle>>any(),
                any(Pageable.class)
        )).thenReturn(new PageImpl<>(
                List.of(vehicle),
                PageRequest.of(0, 10),
                1
        ));

        var result = vehicleService.searchVehicles(
                "DHAKA", "Active", null, null,
                0, 10, "id", "asc"
        );

        assertEquals(1, result.totalElements());
        assertEquals(1, result.content().size());
        assertEquals("DHAKA-TEST-001",
                result.content().get(0).getVehicleNumber());
        assertTrue(result.first());
        assertTrue(result.last());
    }

    @Test
    void deleteVehicleShouldArchiveInsteadOfDeleting() {
        Vehicle vehicle = createVehicle();
        ReflectionTestUtils.setField(vehicle, "id", 1L);

        when(vehicleRepository.findById(1L))
                .thenReturn(Optional.of(vehicle));

        when(assignmentRepository.existsByVehicleIdAndReleasedAtIsNull(1L))
                .thenReturn(false);

        vehicleService.deleteVehicle(1L);

        assertNotNull(vehicle.getArchivedAt());

        verify(vehicleRepository).save(vehicle);
        verify(vehicleRepository, never()).delete(vehicle);
    }

    @Test
    void deleteVehicleWithActiveAssignmentShouldThrowBusinessException() {
        Vehicle vehicle = createVehicle();
        ReflectionTestUtils.setField(vehicle, "id", 1L);

        when(vehicleRepository.findById(1L))
                .thenReturn(Optional.of(vehicle));

        when(assignmentRepository.existsByVehicleIdAndReleasedAtIsNull(1L))
                .thenReturn(true);

        assertThrows(
                BusinessException.class,
                () -> vehicleService.deleteVehicle(1L)
        );

        assertNull(vehicle.getArchivedAt());

        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    @Test
    void restoreVehicleShouldClearArchivedAt() {
        Vehicle vehicle = createVehicle();
        ReflectionTestUtils.setField(vehicle, "id", 1L);
        vehicle.setArchivedAt(Instant.now());

        when(vehicleRepository.findById(1L))
                .thenReturn(Optional.of(vehicle));

        when(vehicleRepository.save(vehicle))
                .thenReturn(vehicle);

        VehicleResponse result = vehicleService.restoreVehicle(1L);

        assertNull(vehicle.getArchivedAt());
        assertEquals("DHAKA-TEST-001", result.getVehicleNumber());

        verify(vehicleRepository).save(vehicle);
    }

    @Test
    void restoreActiveVehicleShouldThrowBusinessException() {
        Vehicle vehicle = createVehicle();
        ReflectionTestUtils.setField(vehicle, "id", 1L);

        when(vehicleRepository.findById(1L))
                .thenReturn(Optional.of(vehicle));

        assertThrows(
                BusinessException.class,
                () -> vehicleService.restoreVehicle(1L)
        );

        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    @Test
    void createVehicleShouldRejectDuplicateVehicleNumber() {
        when(vehicleRepository.existsByVehicleNumberIgnoreCase(
                "DHAKA-TEST-001"
        )).thenReturn(true);

        VehicleRequest request = new VehicleRequest();
        request.setVehicleNumber("DHAKA-TEST-001");
        request.setCompany("Stark Group");
        request.setType("Truck");
        request.setBrand("Toyota");
        request.setModel("Hilux");
        request.setStatus("Active");

        assertThrows(
                BusinessException.class,
                () -> vehicleService.createVehicle(request)
        );

        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }
}