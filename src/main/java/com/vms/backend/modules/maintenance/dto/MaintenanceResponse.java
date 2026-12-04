package com.vms.backend.modules.maintenance.dto;

import com.vms.backend.modules.maintenance.entity.MaintenanceType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record MaintenanceResponse(
        Long id,
        Long vehicleId,
        String vehicleNumber,
        MaintenanceType maintenanceType,
        LocalDate maintenanceDate,
        BigDecimal cost,
        String workshop,
        String notes,
        LocalDate nextMaintenanceDate,
        Instant createdAt,
        Instant updatedAt
) {}