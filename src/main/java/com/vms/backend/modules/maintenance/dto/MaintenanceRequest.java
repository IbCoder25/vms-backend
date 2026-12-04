package com.vms.backend.modules.maintenance.dto;

import com.vms.backend.modules.maintenance.entity.MaintenanceType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MaintenanceRequest(

        @NotNull(message = "Maintenance type is required.")
        MaintenanceType maintenanceType,

        @NotNull(message = "Maintenance date is required.")
        @PastOrPresent(message = "Maintenance date cannot be in the future.")
        LocalDate maintenanceDate,

        @NotNull(message = "Maintenance cost is required.")
        @DecimalMin(value = "0.00", message = "Cost cannot be negative.")
        @Digits(integer = 10, fraction = 2, message = "Cost must have at most 2 decimal places.")
        BigDecimal cost,

        @Size(max = 150, message = "Workshop name must not exceed 150 characters.")
        String workshop,

        @Size(max = 5000, message = "Notes must not exceed 5000 characters.")
        String notes,

        @FutureOrPresent(message = "Next maintenance date must be today or in the future.")
        LocalDate nextMaintenanceDate
) {}