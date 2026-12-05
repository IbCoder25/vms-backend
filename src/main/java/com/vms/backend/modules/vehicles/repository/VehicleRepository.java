package com.vms.backend.modules.vehicles.repository;

import com.vms.backend.modules.vehicles.entity.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, Long>,
        JpaSpecificationExecutor<Vehicle> {

    boolean existsByVehicleNumberIgnoreCase(String vehicleNumber);

    long countByArchivedAtIsNull();

    long countByArchivedAtIsNullAndStatusIgnoreCase(String status);
}