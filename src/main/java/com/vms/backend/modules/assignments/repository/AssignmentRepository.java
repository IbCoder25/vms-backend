package com.vms.backend.modules.assignments.repository;

import com.vms.backend.modules.assignments.entity.DriverVehicleAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AssignmentRepository
        extends JpaRepository<DriverVehicleAssignment, Long> {

    boolean existsByDriverIdAndReleasedAtIsNull(Long driverId);

    boolean existsByVehicleIdAndReleasedAtIsNull(Long vehicleId);

    Optional<DriverVehicleAssignment> findByIdAndReleasedAtIsNull(Long id);

    List<DriverVehicleAssignment> findAllByReleasedAtIsNull();

    List<DriverVehicleAssignment> findAllByOrderByAssignedAtDesc();

    List<DriverVehicleAssignment> findAllByDriverIdOrderByAssignedAtDesc(Long driverId);

    List<DriverVehicleAssignment> findAllByVehicleIdOrderByAssignedAtDesc(Long vehicleId);

    long countByReleasedAtIsNull();

    @Query("""
        SELECT COUNT(DISTINCT a.driver.id)
        FROM DriverVehicleAssignment a
        WHERE a.releasedAt IS NULL
          AND a.driver.archivedAt IS NULL
        """)
    long countDistinctActiveAssignedDrivers();
}