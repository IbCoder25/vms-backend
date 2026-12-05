package com.vms.backend.modules.assignments.service;

import com.vms.backend.common.exception.BusinessException;
import com.vms.backend.modules.assignments.dto.AssignmentRequest;
import com.vms.backend.modules.assignments.dto.AssignmentResponse;
import com.vms.backend.modules.assignments.entity.DriverVehicleAssignment;
import com.vms.backend.modules.assignments.repository.AssignmentRepository;
import com.vms.backend.modules.drivers.entity.Driver;
import com.vms.backend.modules.drivers.repository.DriverRepository;
import com.vms.backend.modules.vehicles.entity.Vehicle;
import com.vms.backend.modules.vehicles.repository.VehicleRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssignmentServiceTest {

    @Mock
    private AssignmentRepository assignmentRepository;

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @InjectMocks
    private AssignmentService assignmentService;

    private Driver createDriver() {
        Driver driver = new Driver();
        ReflectionTestUtils.setField(driver, "id", 1L);
        driver.setFullName("Mohammadou Test");
        driver.setLicenseNumber("CAM-12345");
        driver.setPhoneNumber("+880123456789");
        driver.setStatus("ACTIVE");
        return driver;
    }

    private Vehicle createVehicle() {
        Vehicle vehicle = new Vehicle();
        ReflectionTestUtils.setField(vehicle, "id", 10L);
        vehicle.setVehicleNumber("DHAKA-TEST-001");
        vehicle.setCompany("Stark Group");
        vehicle.setType("Truck");
        vehicle.setBrand("Toyota");
        vehicle.setModel("Hilux");
        vehicle.setStatus("Active");
        return vehicle;
    }

    private AssignmentRequest createRequest() {
        AssignmentRequest request = new AssignmentRequest();
        request.setDriverId(1L);
        request.setVehicleId(10L);
        request.setNotes("Initial assignment");
        return request;
    }

    @Test
    void createAssignmentShouldCreateValidAssignment() {
        Driver driver = createDriver();
        Vehicle vehicle = createVehicle();

        when(driverRepository.findByIdAndArchivedAtIsNull(1L))
                .thenReturn(Optional.of(driver));

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        when(assignmentRepository.existsByDriverIdAndReleasedAtIsNull(1L))
                .thenReturn(false);

        when(assignmentRepository.existsByVehicleIdAndReleasedAtIsNull(10L))
                .thenReturn(false);

        when(assignmentRepository.saveAndFlush(any(DriverVehicleAssignment.class)))
                .thenAnswer(invocation -> {
                    DriverVehicleAssignment assignment =
                            invocation.getArgument(0);

                    ReflectionTestUtils.setField(assignment, "id", 100L);
                    assignment.setAssignedAt(Instant.now());

                    return assignment;
                });

        AssignmentResponse result =
                assignmentService.createAssignment(createRequest());

        assertEquals(100L, result.getId());
        assertEquals(1L, result.getDriverId());
        assertEquals("Mohammadou Test", result.getDriverName());
        assertEquals(10L, result.getVehicleId());
        assertEquals("DHAKA-TEST-001", result.getVehicleNumber());
        assertTrue(result.isActive());

        verify(assignmentRepository).saveAndFlush(
                any(DriverVehicleAssignment.class)
        );
    }

    @Test
    void createAssignmentShouldRejectInactiveDriver() {
        Driver driver = createDriver();
        driver.setStatus("INACTIVE");

        when(driverRepository.findByIdAndArchivedAtIsNull(1L))
                .thenReturn(Optional.of(driver));

        assertThrows(
                BusinessException.class,
                () -> assignmentService.createAssignment(createRequest())
        );

        verify(assignmentRepository, never())
                .saveAndFlush(any(DriverVehicleAssignment.class));
    }

    @Test
    void createAssignmentShouldRejectArchivedVehicle() {
        Driver driver = createDriver();
        Vehicle vehicle = createVehicle();
        vehicle.setArchivedAt(Instant.now());

        when(driverRepository.findByIdAndArchivedAtIsNull(1L))
                .thenReturn(Optional.of(driver));

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        assertThrows(
                BusinessException.class,
                () -> assignmentService.createAssignment(createRequest())
        );

        verify(assignmentRepository, never())
                .saveAndFlush(any(DriverVehicleAssignment.class));
    }

    @Test
    void createAssignmentShouldRejectDriverWithExistingActiveAssignment() {
        Driver driver = createDriver();
        Vehicle vehicle = createVehicle();

        when(driverRepository.findByIdAndArchivedAtIsNull(1L))
                .thenReturn(Optional.of(driver));

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        when(assignmentRepository.existsByDriverIdAndReleasedAtIsNull(1L))
                .thenReturn(true);

        assertThrows(
                BusinessException.class,
                () -> assignmentService.createAssignment(createRequest())
        );

        verify(assignmentRepository, never())
                .saveAndFlush(any(DriverVehicleAssignment.class));
    }

    @Test
    void createAssignmentShouldRejectVehicleWithExistingActiveAssignment() {
        Driver driver = createDriver();
        Vehicle vehicle = createVehicle();

        when(driverRepository.findByIdAndArchivedAtIsNull(1L))
                .thenReturn(Optional.of(driver));

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        when(assignmentRepository.existsByDriverIdAndReleasedAtIsNull(1L))
                .thenReturn(false);

        when(assignmentRepository.existsByVehicleIdAndReleasedAtIsNull(10L))
                .thenReturn(true);

        assertThrows(
                BusinessException.class,
                () -> assignmentService.createAssignment(createRequest())
        );

        verify(assignmentRepository, never())
                .saveAndFlush(any(DriverVehicleAssignment.class));
    }

    @Test
    void releaseAssignmentShouldSetReleasedAt() {
        Driver driver = createDriver();
        Vehicle vehicle = createVehicle();

        DriverVehicleAssignment assignment =
                new DriverVehicleAssignment();

        ReflectionTestUtils.setField(assignment, "id", 100L);
        assignment.setDriver(driver);
        assignment.setVehicle(vehicle);
        assignment.setAssignedAt(Instant.now().minusSeconds(3600));

        when(assignmentRepository.findByIdAndReleasedAtIsNull(100L))
                .thenReturn(Optional.of(assignment));

        when(assignmentRepository.save(assignment))
                .thenReturn(assignment);

        AssignmentResponse result =
                assignmentService.releaseAssignment(100L);

        assertNotNull(assignment.getReleasedAt());
        assertFalse(result.isActive());
        assertEquals(100L, result.getId());

        verify(assignmentRepository).save(assignment);
    }
}