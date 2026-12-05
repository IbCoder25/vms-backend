package com.vms.backend.modules.drivers.service;

import com.vms.backend.common.exception.BusinessException;
import com.vms.backend.modules.assignments.repository.AssignmentRepository;
import com.vms.backend.modules.drivers.dto.DriverRequest;
import com.vms.backend.modules.drivers.dto.DriverResponse;
import com.vms.backend.modules.drivers.entity.Driver;
import com.vms.backend.modules.drivers.repository.DriverRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DriverServiceTest {

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private AssignmentRepository assignmentRepository;

    @InjectMocks
    private DriverService driverService;

    private Driver createDriver() {
        Driver driver = new Driver();
        driver.setFullName("Mohammadou Test");
        driver.setLicenseNumber("CAM-12345");
        driver.setPhoneNumber("+880123456789");
        driver.setStatus("ACTIVE");
        return driver;
    }

    private DriverRequest createRequest() {
        DriverRequest request = new DriverRequest();
        request.setFullName("Mohammadou Test");
        request.setLicenseNumber(" cam-12345 ");
        request.setPhoneNumber("+880123456789");
        request.setEmail("driver@example.com");
        request.setAddress("Dhaka, Bangladesh");
        request.setStatus("ACTIVE");
        return request;
    }

    @Test
    void getAllDriversShouldReturnActiveDrivers() {
        Driver driver = createDriver();

        when(driverRepository.findAllByArchivedAtIsNull())
                .thenReturn(List.of(driver));

        List<DriverResponse> result = driverService.getAllDrivers();

        assertEquals(1, result.size());
        assertEquals("Mohammadou Test", result.get(0).getFullName());
        assertEquals("CAM-12345", result.get(0).getLicenseNumber());

        verify(driverRepository).findAllByArchivedAtIsNull();
    }

    @Test
    void createDriverShouldNormalizeLicenseNumber() {
        DriverRequest request = createRequest();

        when(driverRepository.existsByLicenseNumberIgnoreCase("CAM-12345"))
                .thenReturn(false);

        when(driverRepository.save(any(Driver.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DriverResponse result = driverService.createDriver(request);

        assertEquals("CAM-12345", result.getLicenseNumber());
        assertEquals("Mohammadou Test", result.getFullName());

        verify(driverRepository).save(argThat(driver ->
                "CAM-12345".equals(driver.getLicenseNumber())
        ));
    }

    @Test
    void createDriverShouldRejectDuplicateLicenseNumber() {
        DriverRequest request = createRequest();

        when(driverRepository.existsByLicenseNumberIgnoreCase("CAM-12345"))
                .thenReturn(true);

        assertThrows(
                BusinessException.class,
                () -> driverService.createDriver(request)
        );

        verify(driverRepository, never()).save(any(Driver.class));
    }

    @Test
    void updateDriverShouldRejectInactiveStatusWithActiveAssignment() {
        Driver driver = createDriver();
        ReflectionTestUtils.setField(driver, "id", 1L);

        DriverRequest request = createRequest();
        request.setStatus("INACTIVE");

        when(driverRepository.findByIdAndArchivedAtIsNull(1L))
                .thenReturn(Optional.of(driver));

        when(driverRepository.existsByLicenseNumberIgnoreCaseAndIdNot(
                "CAM-12345", 1L
        )).thenReturn(false);

        when(assignmentRepository.existsByDriverIdAndReleasedAtIsNull(1L))
                .thenReturn(true);

        assertThrows(
                BusinessException.class,
                () -> driverService.updateDriver(1L, request)
        );

        assertEquals("ACTIVE", driver.getStatus());

        verify(driverRepository, never()).save(any(Driver.class));
    }

    @Test
    void deleteDriverShouldRejectDriverWithActiveAssignment() {
        Driver driver = createDriver();
        ReflectionTestUtils.setField(driver, "id", 1L);

        when(driverRepository.findByIdAndArchivedAtIsNull(1L))
                .thenReturn(Optional.of(driver));

        when(assignmentRepository.existsByDriverIdAndReleasedAtIsNull(1L))
                .thenReturn(true);

        assertThrows(
                BusinessException.class,
                () -> driverService.deleteDriver(1L)
        );

        assertNull(driver.getArchivedAt());

        verify(driverRepository, never()).save(any(Driver.class));
    }

    @Test
    void restoreDriverShouldClearArchivedAt() {
        Driver driver = createDriver();
        ReflectionTestUtils.setField(driver, "id", 1L);
        driver.setArchivedAt(Instant.now());

        when(driverRepository.findById(1L))
                .thenReturn(Optional.of(driver));

        when(driverRepository.save(driver))
                .thenReturn(driver);

        DriverResponse result = driverService.restoreDriver(1L);

        assertNull(driver.getArchivedAt());
        assertEquals("Mohammadou Test", result.getFullName());

        verify(driverRepository).save(driver);
    }
}