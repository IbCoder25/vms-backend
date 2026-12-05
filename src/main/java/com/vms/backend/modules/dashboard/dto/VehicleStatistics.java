package com.vms.backend.modules.dashboard.dto;

public record VehicleStatistics(
        long total,
        long active,
        long inactive,
        long underMaintenance
) {}