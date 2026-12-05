package com.vms.backend.modules.maintenance.repository;

import com.vms.backend.modules.maintenance.entity.MaintenanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface MaintenanceRepository extends
        JpaRepository<MaintenanceRecord, Long>,
        JpaSpecificationExecutor<MaintenanceRecord> {

    long countByVehicleId(Long vehicleId);

    @Query("""
        SELECT COALESCE(SUM(m.cost), 0)
        FROM MaintenanceRecord m
        WHERE (:vehicleId IS NULL OR m.vehicle.id = :vehicleId)
    """)
    BigDecimal calculateTotalCost(@Param("vehicleId") Long vehicleId);

    @Query("SELECT COUNT(m) FROM MaintenanceRecord m")
    long countAllMaintenanceRecords();

    @Query("""
        SELECT COALESCE(SUM(m.cost), 0)
        FROM MaintenanceRecord m
        """)
    BigDecimal calculateOverallMaintenanceCost();
}