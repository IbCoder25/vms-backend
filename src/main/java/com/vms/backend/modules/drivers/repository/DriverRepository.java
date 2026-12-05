package com.vms.backend.modules.drivers.repository;

import com.vms.backend.modules.drivers.entity.Driver;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DriverRepository extends JpaRepository<Driver, Long> {

    Optional<Driver> findByIdAndArchivedAtIsNull(Long id);

    List<Driver> findAllByArchivedAtIsNull();

    List<Driver> findAllByArchivedAtIsNotNull();

    boolean existsByLicenseNumberIgnoreCase(String licenseNumber);

    boolean existsByLicenseNumberIgnoreCaseAndIdNot(
            String licenseNumber, Long id
    );

    long countByArchivedAtIsNull();

    long countByArchivedAtIsNullAndStatusIgnoreCase(String status);
}